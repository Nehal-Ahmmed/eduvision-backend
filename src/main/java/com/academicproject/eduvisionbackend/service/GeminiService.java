package com.academicproject.eduvisionbackend.service;

import com.academicproject.eduvisionbackend.dto.AiResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    @Value("${eduvision.gemini.api-key}")
    private String apiKey;

    private final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-lite-latest:generateContent?key=";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiResponse getStructuredResponse(String prompt, String style, String language, String format) {
        String url = API_URL + apiKey;

        String styleInstruction = buildStyleInstruction(style);
        String formatInstruction = buildFormatInstruction(format);
        String languageInstruction = (language != null && !language.isEmpty() && !language.equalsIgnoreCase("English"))
                ? "The response must be written entirely in " + language + ". "
                : "";

        String systemPrompt = "You are an AI academic assistant for university engineering and science students. "
                + styleInstruction + "\n" + formatInstruction + "\n" + languageInstruction
                + "\nRespond ONLY with a valid JSON object matching exactly this structure:\n"
                + "{\n"
                + "  \"topic\": \"Brief title of the topic\",\n"
                + "  \"content\": \"Comprehensive main content explanation (use clear markdown for bullets/formatting if needed)...\",\n"
                + "  \"academicDefinition\": \"Formal, precise scholarly definition of the term...\",\n"
                + "  \"simpleDefinition\": \"Simplified version of definition with everyday analogy...\",\n"
                + "  \"examStandardDescription\": \"Exam-focused summary, common exam questions, or points to remember...\",\n"
                + "  \"tableData\": [[\"Header1\", \"Header2\"], [\"Row1Val1\", \"Row1Val2\"]], // Optional: 2D array representing a comparison or criteria table. Required if format is Difference Table. Provide headers first, then rows. Return empty array [] if not applicable.\n"
                + "  \"flowchartSteps\": [\"Step 1: Description\", \"Step 2: Description\"] // Optional: 1D array representing sequential stages in order. Required if format is Working Principle. Return empty array [] if not applicable.\n"
                + "}\n"
                + "Respond ONLY with raw JSON. Do not wrap it in ```json blocks or include other text.";

        Map<String, Object> requestBody = new HashMap<>();
        Map<String, Object> content = new HashMap<>();
        Map<String, String> part = new HashMap<>();
        part.put("text", systemPrompt + "\n\nQuery: " + prompt);
        content.put("parts", List.of(part));
        requestBody.put("contents", List.of(content));

        try {
            String responseStr = restTemplate.postForObject(url, requestBody, String.class);
            JsonNode root = objectMapper.readTree(responseStr);

            JsonNode candidates = root.path("candidates");
            if (candidates.isMissingNode() || !candidates.isArray() || candidates.isEmpty()) {
                JsonNode promptFeedback = root.path("promptFeedback");
                String blockReason = promptFeedback.path("blockReason").asText("Unknown");
                System.err.println("Gemini API blocked or empty response. Reason: " + blockReason);
                return AiResponse.builder()
                        .topic(prompt)
                        .content("I'm sorry, I couldn't process that request. (" + blockReason + ")")
                        .build();
            }

            JsonNode firstCandidate = candidates.get(0);
            JsonNode finishReason = firstCandidate.path("finishReason");
            if (!finishReason.isMissingNode() && !"STOP".equals(finishReason.asText())) {
                System.err.println("Gemini API finish reason: " + finishReason.asText());
            }

            String textResponse = firstCandidate
                    .path("content").path("parts").get(0).path("text").asText("");

            if (textResponse.isEmpty()) {
                return AiResponse.builder()
                        .topic(prompt)
                        .content("I received an empty response. Please try rephrasing your question.")
                        .build();
            }

            int start = textResponse.indexOf("{");
            int end = textResponse.lastIndexOf("}");
            if (start != -1 && end != -1 && end > start) {
                textResponse = textResponse.substring(start, end + 1);
            }

            try {
                return objectMapper.readValue(textResponse, AiResponse.class);
            } catch (Exception jsonEx) {
                System.err.println("JSON parse error, falling back to plain text: " + jsonEx.getMessage());
                String cleaned = textResponse.replaceAll("[{}\"]", "").trim();
                return AiResponse.builder()
                        .topic(prompt)
                        .content(cleaned.length() > 20 ? cleaned : textResponse)
                        .build();
            }
        } catch (Exception e) {
            System.err.println("\n=================== GEMINI API CALL ERROR ===================");
            System.err.println("EXCEPTION CLASS: " + e.getClass().getName());
            System.err.println("ERROR MESSAGE: " + sanitize(e.getMessage()));
            if (e instanceof org.springframework.web.client.RestClientResponseException) {
                String responseBody = ((org.springframework.web.client.RestClientResponseException) e).getResponseBodyAsString();
                System.err.println("HTTP RESPONSE STATUS: " + ((org.springframework.web.client.RestClientResponseException) e).getStatusCode());
                System.err.println("HTTP RESPONSE BODY: " + responseBody);
            }
            System.err.println("------------------- Filtered Stack Trace -------------------");
            for (StackTraceElement element : e.getStackTrace()) {
                if (element.getClassName().contains("com.academicproject")) {
                    System.err.println("    at " + element.toString());
                }
            }
            System.err.println("=============================================================\n");
            String errorMsg = sanitize(e.getMessage());
            if (errorMsg != null && errorMsg.contains("401")) {
                return AiResponse.builder()
                        .topic("API Error")
                        .content("AI service authentication failed. Please check the API key configuration.")
                        .build();
            } else if (errorMsg != null && errorMsg.contains("429")) {
                return AiResponse.builder()
                        .topic("Rate Limit")
                        .content("Too many requests. Please wait a moment and try again.")
                        .build();
            }
            return AiResponse.builder()
                    .topic(prompt)
                    .content("Sorry, I encountered an error: " + e.getMessage())
                    .build();
        }
    }

    private String buildStyleInstruction(String style) {
        if (style == null || style.isEmpty()) {
            style = "Academic";
        }

        return switch (style.toLowerCase()) {
            case "short answer" ->
                "Explain the topic very concisely and directly in 2-3 sentences inside the \"content\" field.";
            case "exam standard" ->
                "Explain the topic in a structured, detailed, exam-ready layout with key grading points highlighted.";
            case "academic" ->
                "Explain the topic formally and comprehensively, suitable for university student research.";
            case "technical" ->
                "Explain the topic with technical details, specifications, mechanisms, precise terminology, or equations.";
            case "simple word" ->
                "Explain the topic using very simple everyday words, metaphors, and clear analogies.";
            case "creative" ->
                "Explain the topic in a creative, engaging, and thought-provoking manner.";
            case "brainstorming" ->
                "Provide creative ideas, structural breakdowns, and open-ended points.";
            case "chat" ->
                "Explain the topic in a friendly, conversational, and direct tone.";
            default ->
                "Explain the topic in a balanced, informative, student-friendly manner.";
        };
    }

    private String buildFormatInstruction(String format) {
        if (format == null || format.isEmpty()) {
            return "";
        }
        return switch (format.toLowerCase()) {
            case "difference table" ->
                "Focus on comparative details. You MUST generate comparing attributes/criteria inside the \"tableData\" field as a 2D JSON array. The first sub-array should contain column headers (e.g. [\"Metric/Feature\", \"Option A\", \"Option B\"]), and subsequent sub-arrays represent comparative rows.";
            case "working principle" ->
                "Focus on mechanics, stages, and execution process. You MUST generate sequential steps of operation inside the \"flowchartSteps\" field as a 1D JSON array of strings in chronological order (e.g. [\"Step 1: Initialization\", \"Step 2: Processing\", \"Step 3: Termination\"]).";
            case "definition" ->
                "Focus on precise definition and core scope. Ensure \"academicDefinition\" and \"simpleDefinition\" are highly descriptive and highlight edge cases.";
            default ->
                "";
        };
    }

    /**
     * Redacts the Gemini API key from any string before it is logged or returned to a client.
     * Spring's RestTemplate embeds the full request URL (which contains "?key=<apiKey>") in the
     * message of network-level exceptions such as ResourceAccessException, so error text must be
     * sanitized to avoid leaking the key into server logs or HTTP responses.
     */
    private String sanitize(String message) {
        if (message == null) {
            return null;
        }
        String cleaned = message;
        if (apiKey != null && !apiKey.isEmpty()) {
            cleaned = cleaned.replace(apiKey, "***REDACTED***");
        }
        // Fallback: strip any leftover "key=..." query parameter regardless of the value.
        cleaned = cleaned.replaceAll("(?i)key=[^&\\s\"']+", "key=***REDACTED***");
        return cleaned;
    }
}

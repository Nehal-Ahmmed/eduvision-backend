package com.academicproject.eduvisionbackend.controller;

import com.academicproject.eduvisionbackend.dto.AiRequest;
import com.academicproject.eduvisionbackend.dto.AiResponse;
import com.academicproject.eduvisionbackend.entity.AiHistory;
import com.academicproject.eduvisionbackend.service.AiHistoryService;
import com.academicproject.eduvisionbackend.service.GeminiService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class GeminiController {

    private final GeminiService geminiService;
    private final AiHistoryService aiHistoryService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping("/ask")
    public ResponseEntity<AiResponse> askAi(@RequestBody AiRequest request) {
        AiResponse response = geminiService.getStructuredResponse(
            request.getPrompt(), 
            request.getStyle(), 
            request.getLanguage(),
            request.getFormat()
        );
        try {
            aiHistoryService.saveHistory(
                request.getPrompt(),
                objectMapper.writeValueAsString(response),
                request.getStyle(),
                request.getLanguage(),
                request.getFormat()
            );
        } catch (Exception e) {
            System.err.println("Failed to save AI history log: " + e.getMessage());
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<AiHistory>> getHistory() {
        return ResponseEntity.ok(aiHistoryService.getHistory());
    }

    @DeleteMapping("/history")
    public ResponseEntity<Void> clearHistory() {
        aiHistoryService.clearHistory();
        return ResponseEntity.ok().build();
    }
}

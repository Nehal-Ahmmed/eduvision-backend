package com.academicproject.eduvisionbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AiResponse {
    private String topic;
    private String content;
    private String academicDefinition;
    private String simpleDefinition;
    private String examStandardDescription;
    private List<List<String>> tableData;
    private List<String> flowchartSteps;
}

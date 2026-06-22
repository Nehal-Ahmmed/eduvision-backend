package com.academicproject.eduvisionbackend.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class CourseResponseDto {
    private Long id;
    private String code;
    private String title;
    private Double credits;
    private List<Double> ctMarks;
}

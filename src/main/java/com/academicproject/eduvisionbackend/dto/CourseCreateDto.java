package com.academicproject.eduvisionbackend.dto;

import lombok.Data;
import java.util.List;

@Data
public class CourseCreateDto {
    private String code;
    private String title;
    private Double credits;
    private List<Double> ctMarks;
}

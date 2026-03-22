package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

import java.util.Map;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GradesResponse {
    private Double semesterGPA;
    private Double cumulativeGPA;
    private Integer totalCredits;
    private List<MarksSubjectDTO> marksData;
    private Map<String, Integer> gradeDistribution;
}

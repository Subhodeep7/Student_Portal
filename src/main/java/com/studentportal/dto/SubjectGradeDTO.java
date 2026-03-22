package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SubjectGradeDTO {
    private String subjectCode;
    private String subjectName;
    private String faculty;
    private int credits;
    private BigDecimal cat1;
    private BigDecimal cat2;
    private BigDecimal modelExam;
    private BigDecimal finalExam;
    private BigDecimal total;
    private String grade;        // O, A+, A, B+, B, F
    private BigDecimal gradePoint;
}

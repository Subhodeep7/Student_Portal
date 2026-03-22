package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TestResultDTO {
    private String testName;
    private Double totalMarks;
    private Double obtainedMarks;
}

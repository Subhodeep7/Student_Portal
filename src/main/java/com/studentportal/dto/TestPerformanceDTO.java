package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TestPerformanceDTO {
    private String courseCode;
    private String courseType;
    private List<TestResultDTO> tests;
}

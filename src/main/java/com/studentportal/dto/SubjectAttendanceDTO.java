package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SubjectAttendanceDTO {
    private String subjectCode;
    private String subjectName;
    private String faculty;
    private int attended;
    private int total;
    private BigDecimal percentage;
    private int safeBunks;               // classes skippable while staying >= 75%
    private int classesNeededToRecover;  // classes needed to reach 75% (0 if already above)
    private BigDecimal predictedEndSemesterPercent;
    private String status;               // "SAFE", "DANGER", "CRITICAL"
}

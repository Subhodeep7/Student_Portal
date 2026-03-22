package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AttendanceSubjectDTO {
    private String courseCode;
    private String courseTitle;
    private String category;
    private String facultyName;
    private String slot;
    private String roomNo;
    private Integer hoursConducted;
    private Integer hoursAbsent;
    private Double attendancePercentage;
}

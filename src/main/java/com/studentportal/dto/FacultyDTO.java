package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FacultyDTO {
    private String subjectCode;
    private String subjectName;
    private String facultyName;
    private int credits;
}

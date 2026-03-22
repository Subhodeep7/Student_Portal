package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MarksSubjectDTO {
    private String courseCode;
    private String courseTitle;
    private String category;
    private Integer credits;
    private MarksScoreDTO internalMarks;
    private MarksScoreDTO externalMarks;
    private Double totalMarks;
    private String grade;
    private Double gradePoint;
}

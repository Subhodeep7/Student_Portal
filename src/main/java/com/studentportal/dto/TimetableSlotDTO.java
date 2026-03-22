package com.studentportal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.LocalTime;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TimetableSlotDTO {
    private int period;
    private String subjectCode;
    private String subjectName;
    private String room;
    private String startTime;
    private String endTime;
    private String day;
    private String instructor;
}

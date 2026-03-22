package com.studentportal.controller;

import com.studentportal.dto.ExamDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exams")
public class ExamsController {

    @GetMapping("/upcoming")
    public ResponseEntity<Map<String, List<ExamDTO>>> getUpcomingExams(
            @AuthenticationPrincipal UserDetails userDetails) {
        
        // Mock data until scraper is fully upgraded for exams
        List<ExamDTO> exams = new ArrayList<>();
        exams.add(ExamDTO.builder()
                .subject("Data Structures")
                .date("2026-04-15")
                .time("09:00 AM")
                .location("Exam Hall A")
                .build());
        
        exams.add(ExamDTO.builder()
                .subject("Software Engineering")
                .date("2026-04-18")
                .time("10:00 AM")
                .location("Exam Hall B")
                .build());

        Map<String, List<ExamDTO>> response = new HashMap<>();
        response.put("exams", exams);
        
        return ResponseEntity.ok(response);
    }
}

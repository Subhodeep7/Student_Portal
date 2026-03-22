package com.studentportal.controller;

import com.studentportal.dto.AssignmentDTO;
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
@RequestMapping("/api/assignments")
public class AssignmentsController {

    @GetMapping("/pending")
    public ResponseEntity<Map<String, List<AssignmentDTO>>> getPendingAssignments(
            @AuthenticationPrincipal UserDetails userDetails) {
        
        // Mock data until scraper is fully configured for assignments
        List<AssignmentDTO> assignments = new ArrayList<>();
        assignments.add(AssignmentDTO.builder()
                .title("Graph Algorithms Implementation")
                .subject("Data Structures")
                .dueDate("2026-03-25")
                .submitted(false)
                .build());
                
        assignments.add(AssignmentDTO.builder()
                .title("Software Engineering Model Lab")
                .subject("Software Engineering")
                .dueDate("2026-03-23")
                .submitted(false)
                .build());

        Map<String, List<AssignmentDTO>> response = new HashMap<>();
        response.put("assignments", assignments);
        
        return ResponseEntity.ok(response);
    }
}

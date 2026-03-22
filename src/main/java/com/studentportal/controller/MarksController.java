package com.studentportal.controller;

import com.studentportal.dto.GradesResponse;
import com.studentportal.scraper.MarksScraper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/marks")
@RequiredArgsConstructor
public class MarksController {

    private final MarksScraper marksScraper;

    /**
     * GET /api/marks/grades
     * Returns grades, grade letters, and CGPA securely scraped for the authenticated student.
     */
    @GetMapping("/grades")
    public ResponseEntity<GradesResponse> getGrades(
            @AuthenticationPrincipal UserDetails userDetails) {

        GradesResponse grades = marksScraper.scrapeMarks(userDetails.getUsername());
        return ResponseEntity.ok(grades);
    }
}

package com.studentportal.controller;

import com.studentportal.dto.AttendanceAnalyticsResponse;
import com.studentportal.scraper.AttendanceScraper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceScraper attendanceScraper;

    /**
     * GET /api/attendance/analytics
     * Returns attendance analytics directly scraped for the authenticated student.
     */
    @GetMapping("/analytics")
    public ResponseEntity<AttendanceAnalyticsResponse> getAttendanceAnalytics(
            @AuthenticationPrincipal UserDetails userDetails) {

        AttendanceAnalyticsResponse analytics = attendanceScraper.scrapeAttendance(userDetails.getUsername());
        return ResponseEntity.ok(analytics);
    }
}

package com.studentportal.controller;

import com.studentportal.dto.FacultyDTO;
import com.studentportal.entity.Student;
import com.studentportal.entity.Subject;
import com.studentportal.repository.StudentRepository;
import com.studentportal.service.AnalyticsService;
import com.studentportal.service.StudentDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/faculty")
@RequiredArgsConstructor
public class FacultyController {

    private final StudentRepository studentRepository;
    private final StudentDataService studentDataService;
    private final AnalyticsService analyticsService;

    /**
     * GET /api/faculty
     * Returns the list of faculty members mapped to subjects for the authenticated student.
     */
    @GetMapping
    public ResponseEntity<List<FacultyDTO>> getFaculty(
            @AuthenticationPrincipal UserDetails userDetails) {

        Student student = studentRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Student not found"));

        List<Subject> subjects = studentDataService.getFacultyData(student.getId());
        List<FacultyDTO> faculty = analyticsService.buildFacultyList(subjects);

        return ResponseEntity.ok(faculty);
    }
}

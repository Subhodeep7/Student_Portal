package com.studentportal.controller;

import com.studentportal.dto.StudentProfileDTO;
import com.studentportal.entity.Student;
import com.studentportal.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class ProfileController {

    private final StudentRepository studentRepository;

    @GetMapping("/profile")
    public ResponseEntity<StudentProfileDTO> getStudentProfile(@AuthenticationPrincipal UserDetails userDetails) {
        Student student = studentRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Student not found"));

        StudentProfileDTO profileDTO = StudentProfileDTO.builder()
                .studentId(student.getRollNo() != null ? student.getRollNo() : "")
                .name(student.getName() != null ? student.getName() : "Student")
                .email(student.getUsername())
                .program(student.getProgram() != null ? student.getProgram() : "B.Tech")
                .semester(student.getSemester() != null ? student.getSemester() : 1)
                // Using a mock default CGPA here since actual logic queries the DB
                .cgpa(9.2) 
                .build();

        return ResponseEntity.ok(profileDTO);
    }
}

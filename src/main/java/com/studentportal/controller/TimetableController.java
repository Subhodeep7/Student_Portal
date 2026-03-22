package com.studentportal.controller;

import com.studentportal.dto.TimetableDTO;
import com.studentportal.dto.TimetableSlotDTO;
import com.studentportal.entity.Student;
import com.studentportal.entity.TimetableSlot;
import com.studentportal.repository.StudentRepository;
import com.studentportal.service.AnalyticsService;
import com.studentportal.service.StudentDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/timetable")
@RequiredArgsConstructor
public class TimetableController {

    private final StudentRepository studentRepository;
    private final StudentDataService studentDataService;
    private final AnalyticsService analyticsService;

    /**
     * GET /api/timetable/today
     * Returns today's period schedule for the authenticated student.
     */
    @GetMapping("/today")
    public ResponseEntity<TimetableDTO> getTodayTimetable(
            @AuthenticationPrincipal UserDetails userDetails) {

        Student student = studentRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Student not found"));

        int today = LocalDate.now().getDayOfWeek().getValue();

        List<TimetableSlot> slots = studentDataService.getTimetableForDay(student.getId(), today);
        List<TimetableSlotDTO> dtoList = analyticsService.buildTimetableForToday(slots);

        return ResponseEntity.ok(TimetableDTO.builder().classes(dtoList).build());
    }

    /**
     * GET /api/timetable/week
     * Returns the schedule for the entire week (Monday-Sunday).
     */
    @GetMapping("/week")
    public ResponseEntity<TimetableDTO> getWeekTimetable(
            @AuthenticationPrincipal UserDetails userDetails) {

        Student student = studentRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Student not found"));

        // By fetching for days 1-7, we aggregate them.
        // If studentDataService has a getTimetableForWeek, we'd use it. Since it doesn't,
        // we'll fetch all slots from student entity or loop via service.
        List<TimetableSlot> allSlots = student.getTimetableSlots();
        List<TimetableSlotDTO> dtoList = analyticsService.buildTimetableForWeek(allSlots);

        return ResponseEntity.ok(TimetableDTO.builder().classes(dtoList).build());
    }

    @GetMapping("/day/{dayOfWeek}")
    public ResponseEntity<TimetableDTO> getTimetableForDay(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable int dayOfWeek) {

        if (dayOfWeek < 1 || dayOfWeek > 7) {
            return ResponseEntity.badRequest().build();
        }

        Student student = studentRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Student not found"));

        List<TimetableSlot> slots = studentDataService.getTimetableForDay(student.getId(), dayOfWeek);
        List<TimetableSlotDTO> dtoList = analyticsService.buildTimetableForToday(slots);
        
        return ResponseEntity.ok(TimetableDTO.builder().classes(dtoList).build());
    }
}

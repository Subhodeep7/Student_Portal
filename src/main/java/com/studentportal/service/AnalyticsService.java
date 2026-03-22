package com.studentportal.service;

import com.studentportal.dto.*;
import com.studentportal.entity.AttendanceRecord;
import com.studentportal.entity.MarkRecord;
import com.studentportal.entity.Subject;
import com.studentportal.entity.TimetableSlot;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.List;

/**
 * Core analytics engine.
 *
 * Calculations:
 *  1. Attendance % per subject
 *  2. Safe bunks  = floor((attended - 0.75 * total) / 0.75)
 *  3. Classes to recover = ceil((0.75 * total - attended) / 0.25)       when below 75%
 *  4. Predicted end-of-semester %
 *  5. Grade mapping:  ≥90→O(10), ≥80→A+(9), ≥70→A(8), ≥60→B+(7), ≥50→B(6), <50→F(0)
 *  6. CGPA = Σ(grade_point × credits) / Σ(credits)
 */
@Service
public class AnalyticsService {

    private static final double REQUIRED_PERCENTAGE = 75.0;

    @Value("${scraper.semester.total-working-days:90}")
    private int semesterWorkingDays;

    // ─── Attendance Analytics ────────────────────────────────────────────────

    // Attendance & Grades Analytics were migrated natively into the Scraper Modules bypassing Entity aggregation.
    // Preserving Safe Bunks / Recover computation helpers if UI requests them later:

    public int calculateSafeBunks(int attended, int total) {
        if (total == 0) return 0;
        double threshold = 0.75 * total;
        if (attended <= threshold) return 0;
        return (int) Math.floor((attended - threshold) / 0.75);
    }

    public int calculateClassesToRecover(int attended, int total) {
        if (total == 0) return 0;
        double current = total > 0 ? (double) attended / total * 100 : 0;
        if (current >= REQUIRED_PERCENTAGE) return 0;
        double needed = (0.75 * total - attended) / 0.25;
        return (int) Math.ceil(needed);
    }

    public double predictEndSemesterAttendance(int attended, int total, int remainingClasses) {
        int totalFinal    = total + remainingClasses;
        int attendedFinal = attended + remainingClasses;
        return totalFinal > 0 ? (double) attendedFinal / totalFinal * 100.0 : 0.0;
    }

    private int estimateRemainingClasses(int classesHeldSoFar) {
        int remaining = semesterWorkingDays - classesHeldSoFar;
        return Math.max(0, remaining);
    }


    // ─── Grades Analytics ────────────────────────────────────────────────────

    // Marks Analytics are similarly handled upstream inside the Scraper payload generator.


    // ─── Faculty List ─────────────────────────────────────────────────────────

    public List<FacultyDTO> buildFacultyList(List<Subject> subjects) {
        return subjects.stream()
                .map(s -> FacultyDTO.builder()
                        .subjectCode(s.getCode())
                        .subjectName(s.getName())
                        .facultyName(s.getFaculty())
                        .credits(s.getCredits())
                        .build())
                .toList();
    }

    // ─── Timetable ────────────────────────────────────────────────────────────

    public List<TimetableSlotDTO> buildTimetableForToday(List<TimetableSlot> slots) {
        String[] days = {"", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        return slots.stream()
                .map(s -> TimetableSlotDTO.builder()
                        .day(s.getDayOfWeek() >= 1 && s.getDayOfWeek() <= 7 ? days[s.getDayOfWeek()] : "Unknown")
                        .period(s.getPeriod())
                        .subjectCode(s.getSubjectCode())
                        .subjectName(s.getSubjectName())
                        .room(s.getRoom())
                        .startTime(s.getStartTime() != null ? s.getStartTime().toString() : null)
                        .endTime(s.getEndTime() != null ? s.getEndTime().toString() : null)
                        .instructor("Instructor")
                        .build())
                .sorted((a, b) -> Integer.compare(a.getPeriod(), b.getPeriod()))
                .toList();
    }

    public List<TimetableSlotDTO> buildTimetableForWeek(List<TimetableSlot> slots) {
        return buildTimetableForToday(slots); // The logic operates on the collection identically
    }
}

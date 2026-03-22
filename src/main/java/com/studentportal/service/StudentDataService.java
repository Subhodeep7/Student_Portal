package com.studentportal.service;

import com.studentportal.entity.*;
import com.studentportal.exception.ScrapingException;
import com.studentportal.exception.SessionExpiredException;
import com.studentportal.repository.*;
import com.studentportal.scraper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Orchestrates scraping and DB persistence.
 * - Tries to scrape fresh data first.
 * - On failure (scraping or session expired), falls back to stale DB data.
 * - All methods are cached in Redis (1h TTL).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudentDataService {

    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final MarkRecordRepository markRecordRepository;
    private final TimetableSlotRepository timetableSlotRepository;
    private final LoginScraper loginScraper;
    private final AttendanceScraper attendanceScraper;
    private final MarksScraper marksScraper;
    private final TimetableScraper timetableScraper;
    private final com.studentportal.security.AesEncryptionService aesEncryptionService;

    // ─── Attendance ───────────────────────────────────────────────────────────

    @Cacheable(value = "attendance", key = "#studentId")
    @Transactional
    public List<Subject> getAttendanceData(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found: " + studentId));
        String username = student.getUsername();

        List<Subject> subjects = subjectRepository.findByStudentIdWithAttendance(studentId);

        // If login active, wait! The UI endpoint calls the scraper natively now.
        // Returning DB defaults as a fallback mechanism for non API usages.
        return subjects;
    }

    // ─── Marks ────────────────────────────────────────────────────────────────

    @Cacheable(value = "marks", key = "#studentId")
    @Transactional
    public List<Subject> getMarksData(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found: " + studentId));
        String username = student.getUsername();

        List<Subject> subjects = subjectRepository.findByStudentIdWithMarks(studentId);

        // Active scrapes are processed securely within MarksController.
        return subjects;
    }

    // ─── Timetable ────────────────────────────────────────────────────────────

    @Cacheable(value = "timetable", key = "#studentId + ':' + #dayOfWeek")
    @Transactional
    public List<TimetableSlot> getTimetableForDay(Long studentId, int dayOfWeek) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found: " + studentId));
        String username = student.getUsername();

        List<TimetableSlot> existing = timetableSlotRepository
                .findByStudentIdAndDayOfWeekOrderByPeriod(studentId, dayOfWeek);

        if (loginScraper.hasActiveSession(username) && existing.isEmpty()) {
            try {
                List<TimetableSlot> scraped = timetableScraper.scrapeTimetable(username, student);
                timetableSlotRepository.deleteByStudentId(studentId);
                timetableSlotRepository.saveAll(scraped);
                existing = timetableSlotRepository
                        .findByStudentIdAndDayOfWeekOrderByPeriod(studentId, dayOfWeek);
                log.info("Timetable refreshed for student: {}", studentId);
            } catch (SessionExpiredException | ScrapingException e) {
                log.warn("Could not refresh timetable for {} — serving stale data", username);
            }
        }

        return existing;
    }

    // ─── Faculty ──────────────────────────────────────────────────────────────

    @Cacheable(value = "faculty", key = "#studentId")
    public List<Subject> getFacultyData(Long studentId) {
        return subjectRepository.findByStudentId(studentId);
    }

    // ─── Cache Eviction (used by scheduler) ──────────────────────────────────

    @Caching(evict = {
            @CacheEvict(value = "attendance", key = "#studentId"),
            @CacheEvict(value = "marks", key = "#studentId"),
            @CacheEvict(value = "faculty", key = "#studentId")
    })
    public void evictAllCachesForStudent(Long studentId) {
        log.debug("Evicted all caches for student: {}", studentId);
    }

    // ─── Full Data Refresh (used by scheduler) ────────────────────────────────

    @Transactional
    public void refreshAllDataForStudent(Student student) {
        Long studentId  = student.getId();
        String username = student.getUsername();
        log.info("Scheduled refresh starting for student: {}", studentId);

        List<Subject> subjects = subjectRepository.findByStudentId(studentId);

        // Attendance & Marks entity scraping loops are commented out due to endpoint natively returning JSON arrays without DB caching.


        // Timetable
        try {
            List<TimetableSlot> tt = timetableScraper.scrapeTimetable(username, student);
            timetableSlotRepository.deleteByStudentId(studentId);
            timetableSlotRepository.saveAll(tt);
        } catch (Exception e) {
            log.warn("Scheduled timetable refresh failed for {} — stale data preserved", username);
        }

        evictAllCachesForStudent(studentId);
        log.info("Scheduled refresh complete for student: {}", studentId);
    }

    // ─── Persistence Helpers ──────────────────────────────────────────────────

    // ─── Public helpers ──────────────────────────────────────────────────────

    /**
     * Decrypts the stored portal password for re-authentication by the scheduler.
     */
    public String getDecryptedPortalPassword(Student student) {
        return aesEncryptionService.decrypt(student.getEncryptedPassword());
    }

    private void persistAttendanceRecords(List<AttendanceRecord> records) {
        for (AttendanceRecord record : records) {
            AttendanceRecord existing = attendanceRecordRepository
                    .findBySubjectId(record.getSubject().getId())
                    .orElse(record);
            existing.setAttended(record.getAttended());
            existing.setTotal(record.getTotal());
            existing.setPercentage(record.getPercentage());
            existing.setSubject(record.getSubject());
            attendanceRecordRepository.save(existing);
        }
    }

    private void persistMarkRecords(List<MarkRecord> records) {
        for (MarkRecord record : records) {
            MarkRecord existing = markRecordRepository
                    .findBySubjectId(record.getSubject().getId())
                    .orElse(record);
            existing.setCat1(record.getCat1());
            existing.setCat2(record.getCat2());
            existing.setModelExam(record.getModelExam());
            existing.setFinalExam(record.getFinalExam());
            existing.setTotal(record.getTotal());
            existing.setGrade(record.getGrade());
            existing.setGradePoint(record.getGradePoint());
            existing.setSubject(record.getSubject());
            markRecordRepository.save(existing);
        }
    }
}

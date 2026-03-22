package com.studentportal.scheduler;

import com.studentportal.entity.Student;
import com.studentportal.repository.StudentRepository;
import com.studentportal.scraper.LoginScraper;
import com.studentportal.service.StudentDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scheduled job that refreshes academic data for all active students every 6 hours.
 * On any scraping failure, stale DB data is preserved and Redis cache is not evicted.
 * Disabled via SCHEDULER_ENABLED=false environment variable.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class DataRefreshScheduler {

    private final StudentRepository studentRepository;
    private final StudentDataService studentDataService;
    private final LoginScraper loginScraper;

    @Scheduled(cron = "${scheduler.refresh-cron}")
    public void refreshAllStudentsData() {
        log.info("=== Scheduled data refresh starting ===");

        List<Student> activeStudents = studentRepository.findAll().stream()
                .filter(Student::isActive)
                .toList();

        log.info("Refreshing data for {} active students", activeStudents.size());
        int success = 0, failed = 0;

        for (Student student : activeStudents) {
            if (!loginScraper.hasActiveSession(student.getUsername())) {
                // Re-login using stored encrypted password
                try {
                    String decryptedPassword = getDecryptedPassword(student);
                    loginScraper.login(student.getUsername(), decryptedPassword);
                } catch (Exception e) {
                    log.warn("Cannot re-login for student {}: {}. Skipping.", student.getUsername(), e.getMessage());
                    failed++;
                    continue;
                }
            }

            try {
                studentDataService.refreshAllDataForStudent(student);
                success++;
            } catch (Exception e) {
                log.error("Refresh failed for student {}: {}", student.getUsername(), e.getMessage());
                failed++;
            }
        }

        log.info("=== Scheduled refresh complete: {} success, {} failed ===", success, failed);
    }

    private String getDecryptedPassword(Student student) {
        // The AES encryption service decrypts the stored portal password
        // This is injected via the service to keep decryption logic contained
        return studentDataService.getDecryptedPortalPassword(student);
    }
}

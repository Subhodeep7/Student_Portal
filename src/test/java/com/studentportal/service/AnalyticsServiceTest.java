package com.studentportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.studentportal.entity.MarkRecord;
import com.studentportal.entity.Subject;

class AnalyticsServiceTest {

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService();
        ReflectionTestUtils.setField(analyticsService, "semesterWorkingDays", 90);
    }

    @Test
    void testCalculateSafeBunks() {
        // 80/100 = 80%. Needed to stay >= 75%.
        // 80 - 0.75*100 = 80 - 75 = 5.
        // 5 / 0.75 = 6.66 -> floor(6.66) = 6
        assertEquals(6, analyticsService.calculateSafeBunks(80, 100));
        
        // 70/100 = 70%. Below 75%. Should be 0.
        assertEquals(0, analyticsService.calculateSafeBunks(70, 100));
    }

    @Test
    void testCalculateClassesToRecover() {
        // 70/100 = 70%. Need 75%.
        // (0.75*100 - 70) / 0.25 = 5 / 0.25 = 20
        assertEquals(20, analyticsService.calculateClassesToRecover(70, 100));
        
        // 80/100 = 80%. Already >= 75%. Should be 0.
        assertEquals(0, analyticsService.calculateClassesToRecover(80, 100));
    }

    @Test
    void testCalculateCgpa() {
        Subject s1 = Subject.builder()
                .credits(4)
                .markRecord(MarkRecord.builder().gradePoint(BigDecimal.valueOf(9.0)).build())
                .build();
        Subject s2 = Subject.builder()
                .credits(3)
                .markRecord(MarkRecord.builder().gradePoint(BigDecimal.valueOf(8.0)).build())
                .build();
        
        // (9*4 + 8*3) / (4+3) = (36 + 24) / 7 = 60 / 7 = 8.5714 -> 8.57
        BigDecimal cgpa = analyticsService.calculateCgpa(List.of(s1, s2));
        assertEquals(new BigDecimal("8.57"), cgpa);
    }

    @Test
    void testCalculateCgpa_EmptyList() {
        assertEquals(BigDecimal.ZERO, analyticsService.calculateCgpa(Collections.emptyList()));
    }
}

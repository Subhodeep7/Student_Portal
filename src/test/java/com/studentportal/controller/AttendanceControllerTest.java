package com.studentportal.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.studentportal.dto.AttendanceAnalyticsResponse;
import com.studentportal.entity.Student;
import com.studentportal.repository.StudentRepository;
import com.studentportal.service.AnalyticsService;
import com.studentportal.service.StudentDataService;

@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.test.context.TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb",
    "spring.datasource.driverClassName=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=password",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "spring.redis.host=localhost",
    "spring.redis.port=6379",
    "jwt.secret=YXNkZmFzZGZhc2RmYXNkZmFzZGZhc2RmYXNkZmFzZGZhc2RmYXNkZmFzZGZhc2RmYXNkZmFzZGZhc2RmYXNkZmFzZGZhc2RmYXNkZmFzZGY=",
    "encryption.key=MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI=",
    "jwt.access-token-expiration=3600",
    "jwt.refresh-token-expiration=604800",
    "portal.base-url=http://mock-portal.com",
    "portal.login-url=/login",
    "portal.csrf-token-selector=input[name=_csrf]",
    "portal.session.cookie-name=JSESSIONID",
    "portal.session.redis-ttl-seconds=7200",
    "scraper.user-agent=Mozilla/5.0",
    "scraper.connect-timeout=5000",
    "scraper.read-timeout=5000"
})
class AttendanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StudentRepository studentRepository;

    @MockBean
    private StudentDataService studentDataService;

    @MockBean
    private AnalyticsService analyticsService;

    @MockBean
    private org.springframework.data.redis.core.StringRedisTemplate redisTemplate;

    @Test
    @WithMockUser(username = "testuser")
    void testGetAttendanceAnalytics() throws Exception {
        Student student = Student.builder()
                .username("testuser")
                .name("Test Student")
                .rollNo("RA123")
                .build();

        when(studentRepository.findByUsername("testuser")).thenReturn(Optional.of(student));
        when(studentDataService.getAttendanceData(anyLong())).thenReturn(Collections.emptyList());
        
        AttendanceAnalyticsResponse response = AttendanceAnalyticsResponse.builder()
                .studentName("Test Student")
                .rollNo("RA123")
                .overallAttendancePercent(BigDecimal.valueOf(85.0))
                .subjects(Collections.emptyList())
                .build();
        
        when(analyticsService.buildAttendanceAnalytics(student, Collections.emptyList())).thenReturn(response);

        mockMvc.perform(get("/api/attendance/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Test Student"))
                .andExpect(jsonPath("$.overallAttendancePercent").value(85.0));
    }
}

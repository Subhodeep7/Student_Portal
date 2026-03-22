package com.studentportal.service;

import com.studentportal.dto.LoginRequest;
import com.studentportal.dto.LoginResponse;
import com.studentportal.entity.Student;
import com.studentportal.exception.PortalAuthException;
import com.studentportal.repository.StudentRepository;
import com.studentportal.scraper.LoginScraper;
import com.studentportal.security.AesEncryptionService;
import com.studentportal.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final StudentRepository studentRepository;
    private final LoginScraper loginScraper;
    private final JwtTokenProvider jwtTokenProvider;
    private final AesEncryptionService aesEncryptionService;
    private final org.springframework.security.authentication.AuthenticationManager authenticationManager;

    @Value("${jwt.access-token-expiry}")
    private long accessTokenExpiryMs;

    @Value("${jwt.refresh-token-expiry}")
    private long refreshTokenExpiryMs;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();
        log.info("Login attempt for user: {}", username);

        // 1. Attempt strict DB Spring Security Validation using AesPasswordEncoder
        boolean localAuthSuccess = false;
        try {
            authenticationManager.authenticate(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(username, password)
            );
            localAuthSuccess = true;
            log.info("Local Spring Security Authentication successful for {}", username);
        } catch (org.springframework.security.core.AuthenticationException e) {
            log.warn("Local authentication failed for {}: {}. Falling back to Portal Scraper.", username, e.getMessage());
        }

        Student student;
        // 2. Fallback to Portal Verification if user is new or changed passwords
        if (!localAuthSuccess) {
            log.info("Validating credentials strictly against the Source of Truth Portal...");
            boolean portalSuccess = loginScraper.login(username, password);
            
            if (!portalSuccess) {
                log.error("AuthService: Explicit portal login failure explicitly intercepted for {}", username);
                throw new PortalAuthException("Authentication Failed: Invalid Credentials");
            }
            
            // 3. Upsert newly verified portal credentials into DB
            student = studentRepository.findByUsername(username).orElse(null);
            if (student == null) {
                student = Student.builder()
                        .username(username)
                        .encryptedPassword(aesEncryptionService.encrypt(password))
                        .active(true)
                        .build();
            } else {
                student.setEncryptedPassword(aesEncryptionService.encrypt(password));
            }
        } else {
            student = studentRepository.findByUsername(username).orElseThrow();
        }

        student.setLastLogin(LocalDateTime.now());
        studentRepository.save(student);

        // 4. Issue standard JWT tokens post verification
        String accessToken  = jwtTokenProvider.generateAccessToken(username);
        String refreshToken = jwtTokenProvider.generateRefreshToken(username);

        log.info("Login successful for user: {}", username);

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .accessTokenExpiresIn(accessTokenExpiryMs / 1000)
                .refreshTokenExpiresIn(refreshTokenExpiryMs / 1000)
                .username(username)
                .name(student.getName())
                .build();
    }

    public LoginResponse refresh(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken) || !jwtTokenProvider.isRefreshToken(refreshToken)) {
            throw new PortalAuthException("Invalid or expired refresh token");
        }
        String username    = jwtTokenProvider.extractUsername(refreshToken);
        String accessToken = jwtTokenProvider.generateAccessToken(username);
        String newRefresh  = jwtTokenProvider.generateRefreshToken(username);

        Student student = studentRepository.findByUsername(username).orElse(null);

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRefresh)
                .accessTokenExpiresIn(accessTokenExpiryMs / 1000)
                .refreshTokenExpiresIn(refreshTokenExpiryMs / 1000)
                .username(username)
                .name(student != null ? student.getName() : null)
                .build();
    }
}

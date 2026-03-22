package com.studentportal.controller;

import com.studentportal.dto.LoginRequest;
import com.studentportal.dto.LoginResponse;
import com.studentportal.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/login
     * Authenticates against the student portal and returns a JWT token pair.
     *
     * Request:  { "username": "RA2111...", "password": "..." }
     * Response: { "accessToken": "...", "refreshToken": "...",
     *             "accessTokenExpiresIn": 3600, "refreshTokenExpiresIn": 604800,
     *             "username": "RA2111...", "name": "John Doe" }
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * POST /api/auth/refresh
     * Issues a new access token given a valid refresh token.
     *
     * Request header: Authorization: Bearer <refreshToken>
     * Response: same structure as /login
     */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@RequestHeader("Authorization") String authHeader) {
        String refreshToken = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
        return ResponseEntity.ok(authService.refresh(refreshToken));
    }
}

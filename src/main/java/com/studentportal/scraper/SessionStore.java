package com.studentportal.scraper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentportal.security.AesEncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Redis-backed session store for portal cookies.
 *
 * <p>The full cookie map from Selenium is serialized as JSON,
 * AES-encrypted, then stored in Redis with a configurable TTL.
 * This allows all scrapers to reuse the same authenticated session
 * without re-logging in on every request.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionStore {

    private static final String KEY_PREFIX = "portal:session:";

    private final StringRedisTemplate redisTemplate;
    private final AesEncryptionService aesEncryptionService;
    private final ObjectMapper objectMapper;

    @Value("${portal.session.redis-ttl-seconds}")
    private long ttlSeconds;

    /**
     * Stores the full cookie map for a user, AES-encrypted as JSON.
     */
    public void storeCookies(String username, Map<String, String> cookies) {
        try {
            String json      = objectMapper.writeValueAsString(cookies);
            String encrypted = aesEncryptionService.encrypt(json);
            redisTemplate.opsForValue().set(key(username), encrypted, ttlSeconds, TimeUnit.SECONDS);
            log.debug("Stored {} cookies for user: {}", cookies.size(), username);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize cookies for user {}: {}", username, e.getMessage());
        }
    }

    /**
     * Returns the full cookie map for a user, decrypted from Redis.
     * Returns an empty map if no session exists or if decryption fails.
     */
    public Map<String, String> getCookies(String username) {
        String encrypted = redisTemplate.opsForValue().get(key(username));
        if (encrypted == null) {
            return Collections.emptyMap();
        }
        try {
            String json = aesEncryptionService.decrypt(encrypted);
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            log.warn("Failed to deserialize cookies for user {}: {}", username, e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Returns true if there is an active (non-expired) session for the user.
     */
    public boolean hasSession(String username) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(username)));
    }

    /**
     * Removes the session for the user (on logout or detected expiry).
     */
    public void invalidate(String username) {
        redisTemplate.delete(key(username));
        log.debug("Session invalidated for user: {}", username);
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private String key(String username) {
        return KEY_PREFIX + username;
    }
}

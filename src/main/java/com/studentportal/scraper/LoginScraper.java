package com.studentportal.scraper;

import com.studentportal.exception.PortalAuthException;
import com.studentportal.security.AesEncryptionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Coordinator for portal authentication and session management.
 *
 * <p><b>Architecture</b>:
 * {@link PortalLoginService} (Selenium) → {@link SessionStore} (Redis) → Jsoup scrapers.
 *
 * <p>This class is responsible for:
 * <ul>
 *   <li>Delegating authentication to {@link PortalLoginService}</li>
 *   <li>Persisting the full cookie map via {@link SessionStore}</li>
 *   <li>Providing cookies to scrapers</li>
 *   <li>Triggering re-login when a session is detected as expired</li>
 * </ul>
 * It does <b>not</b> implement any login logic itself.
 */
@Slf4j
@Component
public class LoginScraper {

    private final PortalLoginService portalLoginService;
    private final SessionStore sessionStore;
    private final AesEncryptionService aesEncryptionService;
    private final StringRedisTemplate redisTemplate;

    // Keep username → encrypted-password in a Redis side-channel for auto-relogin
    private static final String CRED_KEY_PREFIX = "portal:creds:";

    @Value("${portal.session.redis-ttl-seconds}")
    private long sessionTtlSeconds;

    public LoginScraper(PortalLoginService portalLoginService,
                        SessionStore sessionStore,
                        AesEncryptionService aesEncryptionService,
                        StringRedisTemplate redisTemplate) {
        this.portalLoginService  = portalLoginService;
        this.sessionStore        = sessionStore;
        this.aesEncryptionService = aesEncryptionService;
        this.redisTemplate       = redisTemplate;
    }

    /**
     * Logs into the portal via Selenium and stores all cookies in Redis.
     * Also caches the encrypted password for auto-relogin on session expiry.
     */
    public boolean login(String username, String password) {
        log.info("LoginScraper: login requested for {}", username);

        try {
            Map<String, String> cookies = portalLoginService.login(username, password);
            if (cookies == null || cookies.isEmpty()) {
                log.warn("LoginScraper: received empty cookies indicating authentication failure for {}", username);
                return false;
            }

            sessionStore.storeCookies(username, cookies);

            // Cache encrypted password for automatic re-login on expiry
            redisTemplate.opsForValue().set(
                    CRED_KEY_PREFIX + username,
                    aesEncryptionService.encrypt(password),
                    sessionTtlSeconds * 2,      // keep creds a bit longer than session
                    java.util.concurrent.TimeUnit.SECONDS
            );

            log.info("LoginScraper: session stored for {}, {} cookies", username, cookies.size());
            return true;
        } catch (Exception e) {
            log.error("LoginScraper: Scraper process failed for {} - {}", username, e.getMessage());
            return false;
        }
    }

    /**
     * Returns the full cookie map for the user.
     * Returns empty map if no session exists.
     */
    public Map<String, String> getCookies(String username) {
        return sessionStore.getCookies(username);
    }

    /**
     * Returns true if there is a cached session for the user.
     */
    public boolean hasActiveSession(String username) {
        return sessionStore.hasSession(username);
    }

    /**
     * Invalidates the cached session.
     */
    public void invalidateSession(String username) {
        sessionStore.invalidate(username);
    }

    /**
     * Re-authenticates using the cached password when a session has expired.
     * Called by scrapers when they detect a redirect to the login page.
     *
     * @throws PortalAuthException if no cached credentials are available
     */
    public Map<String, String> relogin(String username) {
        log.warn("LoginScraper: session expired for {}, attempting re-login", username);
        sessionStore.invalidate(username);

        String encryptedPw = redisTemplate.opsForValue().get(CRED_KEY_PREFIX + username);
        if (encryptedPw == null || encryptedPw.isBlank()) {
            throw new PortalAuthException(
                    "Session expired and no cached credentials for re-login. User must log in again.");
        }

        String password = aesEncryptionService.decrypt(encryptedPw);
        Map<String, String> freshCookies = portalLoginService.login(username, password);
        sessionStore.storeCookies(username, freshCookies);
        log.info("LoginScraper: re-login successful for {}", username);
        return freshCookies;
    }
}

package com.studentportal.scraper;

import com.studentportal.exception.PortalAuthException;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Primary portal login service using headless Selenium.
 *
 * <p>Handles the complete SRM Academia / Zoho IAM multi-step login:
 * <ol>
 *   <li>Navigate to portal login page</li>
 *   <li>Switch into the {@code #signinFrame} iframe</li>
 *   <li>Enter email (username) and click Next</li>
 *   <li>Enter password and click Sign In</li>
 *   <li>Detect and dismiss "Maximum concurrent sessions" page</li>
 *   <li>Capture all cookies from the authenticated session</li>
 * </ol>
 * Returns a {@code Map<String, String>} of all portal cookies for use
 * by Jsoup scrapers.</p>
 */
@Slf4j
@Component
public class PortalLoginService {

    @Value("${portal.base-url}")
    private String baseUrl;

    @Value("${portal.login-url}")
    private String loginPath;

    /**
     * Performs a full Selenium login and returns all captured cookies.
     *
     * @param username portal email / username
     * @param password portal password (never logged)
     * @return map of all cookies from the authenticated portal session
     */
    public Map<String, String> login(String username, String password) {
        WebDriver driver = null;
        try {
            driver = createDriver();

            String loginUrl = baseUrl + loginPath;
            log.info("PortalLoginService: navigating to login page for {}", username);
            driver.get(loginUrl);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(25));

            // ── Step 1: Switch into the Zoho login iframe ─────────────────────
            log.debug("Waiting for signinFrame iframe...");
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(By.id("signinFrame")));

            // ── Step 2: Enter email ────────────────────────────────────────────
            log.debug("Entering email...");
            WebElement emailField = wait.until(
                    ExpectedConditions.elementToBeClickable(By.id("login_id")));
            emailField.clear();
            emailField.sendKeys(username);

            WebElement nextBtn = wait.until(
                    ExpectedConditions.elementToBeClickable(By.id("nextbtn")));
            nextBtn.click();

            // ── Step 2a: CAPTCHA guard ─────────────────────────────────────────
            try {
                WebElement captcha = new WebDriverWait(driver, Duration.ofSeconds(3))
                        .until(ExpectedConditions.presenceOfElementLocated(By.id("captcha")));
                if (captcha.isDisplayed()) {
                    throw new PortalAuthException(
                            "CAPTCHA required. Please log in manually in a browser to clear it, then retry.");
                }
            } catch (PortalAuthException e) {
                throw e;
            } catch (Exception ignored) {
                // No CAPTCHA — normal flow
            }

            // ── Step 3: Enter password ─────────────────────────────────────────
            log.debug("Waiting for password field...");
            WebElement passField = wait.until(
                    ExpectedConditions.elementToBeClickable(By.id("password")));
            passField.clear();
            passField.sendKeys(password);

            WebElement signInBtn = wait.until(
                    ExpectedConditions.elementToBeClickable(By.id("nextbtn")));
            signInBtn.click();

            // ── Step 4: Switch back to main document ──────────────────────────
            driver.switchTo().defaultContent();

            // ── Step 5: Handle "Maximum concurrent sessions" page ─────────────
            try {
                WebElement terminateBtn = new WebDriverWait(driver, Duration.ofSeconds(8))
                        .until(ExpectedConditions.elementToBeClickable(
                                By.xpath("//button[contains(translate(text(),'ABCDEFGHIJKLMNOPQRSTUVWXYZ'," +
                                        "'abcdefghijklmnopqrstuvwxyz'),'terminate')]")));
                log.info("Session limit page detected — clicking terminate button");
                terminateBtn.click();
            } catch (Exception e) {
                log.debug("No session limit page — continuing to dashboard");
            }

            // ── Step 6: Wait for dashboard ────────────────────────────────────
            log.info("Waiting for post-login redirect...");
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.urlContains("#WELCOME"),
                    ExpectedConditions.urlContains("dashboard"),
                    ExpectedConditions.urlContains("home"),
                    ExpectedConditions.urlContains("academia.srmist.edu.in/srm_university"),
                    ExpectedConditions.urlContains("block-sessions"),
                    ExpectedConditions.urlContains("preannouncement")
            ));

            // ── Step 7: Collect all cookies ───────────────────────────────────
            Set<Cookie> seleniumCookies = driver.manage().getCookies();
            Map<String, String> cookieMap = new HashMap<>();
            for (Cookie c : seleniumCookies) {
                cookieMap.put(c.getName(), c.getValue());
            }

            if (cookieMap.isEmpty()) {
                throw new PortalAuthException("Login appeared to succeed but no cookies were captured.");
            }

            log.info("PortalLoginService: login successful, captured {} cookies for {}",
                    cookieMap.size(), username);
            return cookieMap;

        } catch (PortalAuthException e) {
            throw e;
        } catch (Exception e) {
            log.error("PortalLoginService: login error for {}: {}", username, e.getMessage());
            throw new PortalAuthException("Selenium login failed: " + e.getMessage(), e);
        } finally {
            if (driver != null) {
                try { driver.quit(); } catch (Exception ignored) {}
            }
        }
    }

    // ── Private Helpers ────────────────────────────────────────────────────────

    private WebDriver createDriver() {
        ChromeOptions options = new ChromeOptions();

        // Auto-detect Chrome binary via CHROMIUM_BIN env var set in Docker.
        // Falls back to ChromeDriver's own detection if not set.
        String chromiumBin = System.getenv("CHROMIUM_BIN");
        if (chromiumBin != null && !chromiumBin.isBlank()) {
            options.setBinary(chromiumBin);
        }

        options.addArguments(
                "--headless=new",
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--disable-gpu",
                "--disable-software-rasterizer",
                "--window-size=1920,1080",
                "--remote-allow-origins=*"
        );

        return new ChromeDriver(options);
    }
}

package com.studentportal.scraper;

import com.studentportal.dto.GradesResponse;
import com.studentportal.dto.MarksScoreDTO;
import com.studentportal.dto.MarksSubjectDTO;
import com.studentportal.exception.PortalAuthException;
import com.studentportal.exception.ScrapingException;
import com.studentportal.exception.SessionExpiredException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class MarksScraper {

    private final LoginScraper loginScraper;

    @Value("${portal.base-url}")
    private String baseUrl;

    @Value("${portal.endpoints.marks}")
    private String marksPath;

    @Retryable(
            retryFor = {ScrapingException.class},
            maxAttemptsExpression = "${scraper.retry.max-attempts:3}",
            backoff = @Backoff(
                    delayExpression = "${scraper.retry.initial-interval:2000}",
                    multiplierExpression = "${scraper.retry.multiplier:1.5}",
                    maxDelayExpression = "${scraper.retry.max-interval:10000}"
            )
    )
    public GradesResponse scrapeMarks(String username) {
        log.info("Selenium DOM scrape initiated for Marks: {}", username);

        Map<String, String> cookies = loginScraper.getCookies(username);
        if (cookies.isEmpty()) {
            throw new SessionExpiredException("No active session for user: " + username);
        }

        return doScrape(username, cookies, false);
    }

    private GradesResponse doScrape(String username, Map<String, String> cookies, boolean isRetry) {
        WebDriver driver = null;
        try {
            driver = createDriver();

            // 1. Visit base URL to set domain context for cookie injection
            driver.get(baseUrl);

            // 2. Inject authenticated Redis session cookies
            for (Map.Entry<String, String> entry : cookies.entrySet()) {
                driver.manage().addCookie(new Cookie(entry.getKey(), entry.getValue()));
            }

            // 3. Navigate to actual Single Page App Fragment for Marks
            String targetUrl = baseUrl + "/#Page:My_Marks"; // Defaulting to standard Zoho hash
            driver.get(targetUrl);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));

            // Detect Session Expiry (redirects back to login)
            if (isSessionExpired(driver.getCurrentUrl())) {
                if (isRetry) {
                    loginScraper.invalidateSession(username);
                    throw new SessionExpiredException("Session expired (after relogin) for user: " + username);
                }
                log.warn("Session expired detected in Selenium for {}. Triggering re-login.", username);
                driver.quit();
                Map<String, String> freshCookies = loginScraper.relogin(username);
                return doScrape(username, freshCookies, true);
            }

            // 4. Wait for Zoho Javascript engine to render the exact table component
            wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("table")));
            Thread.sleep(2000);

            // 5. Extract OuterHTML
            String pageSource = driver.getPageSource();
            Document doc = Jsoup.parse(pageSource);

            return parseMarksData(doc);

        } catch (SessionExpiredException | PortalAuthException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error spanning Selenium for Marks {}: {}", username, e.getMessage());
            throw new ScrapingException("Failed to run Selenium DOM pull: " + e.getMessage(), e);
        } finally {
            if (driver != null) {
                try { driver.quit(); } catch (Exception ignored) {}
            }
        }
    }

    private boolean isSessionExpired(String url) {
        return url.contains("login") || url.contains("accounts.zoho") || url.contains("signin");
    }

    private GradesResponse parseMarksData(Document doc) {
        List<MarksSubjectDTO> subjects = new ArrayList<>();
        Map<String, Integer> gradeDistribution = new HashMap<>();
        
        double weightedSum = 0;
        int totalCredits = 0;

        Elements rows = doc.select("table:eq(0) tr:gt(0)");

        for (Element row : rows) {
            Elements cells = row.select("td");
            if (cells.size() < 8) continue;

            try {
                String courseCode = cells.get(0).text().trim().replaceAll("(?i)\\s*regular\\s*", "");
                String courseTitle = cells.get(1).text().trim();
                String category = cells.get(2).text().trim();
                int credits = parseIntSafe(cells.get(3).text());
                
                String[] internal =  cells.get(4).text().trim().split("/");
                String[] external =  cells.get(5).text().trim().split("/");

                MarksScoreDTO intMarks = MarksScoreDTO.builder().build();
                MarksScoreDTO extMarks = MarksScoreDTO.builder().build();

                if(internal.length == 2) {
                   intMarks.setObtained(parseDoubleSafe(internal[0]));
                   intMarks.setTotal(parseDoubleSafe(internal[1]));
                }
                if(external.length == 2) {
                   extMarks.setObtained(parseDoubleSafe(external[0]));
                   extMarks.setTotal(parseDoubleSafe(external[1]));
                }

                double totalMarks = parseDoubleSafe(cells.get(6).text());
                String grade = cells.get(7).text().trim();
                double gradePoint = mapToGradePoint(grade);

                totalCredits += credits;
                weightedSum += (gradePoint * credits);
                
                String mappedKey = grade.replace("+", "_PLUS");
                gradeDistribution.put(mappedKey, gradeDistribution.getOrDefault(mappedKey, 0) + 1);

                subjects.add(MarksSubjectDTO.builder()
                        .courseCode(courseCode)
                        .courseTitle(courseTitle)
                        .category(category)
                        .credits(credits)
                        .internalMarks(intMarks)
                        .externalMarks(extMarks)
                        .totalMarks(totalMarks)
                        .grade(grade)
                        .gradePoint(gradePoint)
                        .build());
            } catch (Exception e) {
                log.warn("Failed parsing marks row: {}", row.text());
            }
        }

        double cgpa = totalCredits > 0 ? (weightedSum / totalCredits) : 0.0;

        return GradesResponse.builder()
                .semesterGPA(Math.round(cgpa * 100.0) / 100.0)
                .cumulativeGPA(Math.round(cgpa * 100.0) / 100.0)
                .totalCredits(totalCredits)
                .marksData(subjects)
                .gradeDistribution(gradeDistribution)
                .build();
    }

    private double mapToGradePoint(String grade) {
        return switch (grade) {
            case "O" , "A+"-> 10.0;
            case "A"  -> 9.0;
            case "B+" -> 8.0;
            case "B"  -> 7.0;
            case "C"  -> 6.0;
            case "W" , "F" , "I" -> 0.0;
            default   -> 0.0;
        };
    }

    private int parseIntSafe(String val) {
        try {
            return Integer.parseInt(val.replaceAll("[^0-9]", "").trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private double parseDoubleSafe(String val) {
        try {
            return Double.parseDouble(val.replaceAll("[^0-9.]", "").trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private WebDriver createDriver() {
        ChromeOptions options = new ChromeOptions();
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

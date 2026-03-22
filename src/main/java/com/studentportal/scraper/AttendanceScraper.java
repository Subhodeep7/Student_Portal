package com.studentportal.scraper;

import com.studentportal.dto.AttendanceAnalyticsResponse;
import com.studentportal.dto.AttendanceSubjectDTO;
import com.studentportal.dto.TestPerformanceDTO;
import com.studentportal.dto.TestResultDTO;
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
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AttendanceScraper {

    private final LoginScraper loginScraper;

    @Value("${portal.base-url}")
    private String baseUrl;

    @Value("${portal.endpoints.attendance}")
    private String attendancePath;

    @Retryable(
            retryFor = {ScrapingException.class},
            maxAttemptsExpression = "${scraper.retry.max-attempts:3}",
            backoff = @Backoff(
                    delayExpression = "${scraper.retry.initial-interval:2000}",
                    multiplierExpression = "${scraper.retry.multiplier:1.5}",
                    maxDelayExpression = "${scraper.retry.max-interval:10000}"
            )
    )
    public AttendanceAnalyticsResponse scrapeAttendance(String username) {
        log.info("Selenium DOM scrape initiated for Attendance: {}", username);

        Map<String, String> cookies = loginScraper.getCookies(username);
        if (cookies.isEmpty()) {
            throw new SessionExpiredException("No active session for user: " + username);
        }

        return doScrape(username, cookies, false);
    }

    private AttendanceAnalyticsResponse doScrape(String username, Map<String, String> cookies, boolean isRetry) {
        WebDriver driver = null;
        try {
            driver = createDriver();

            // 1. Visit base URL to set domain context for cookie injection
            driver.get(baseUrl);

            // 2. Inject authenticated Redis session cookies
            for (Map.Entry<String, String> entry : cookies.entrySet()) {
                driver.manage().addCookie(new Cookie(entry.getKey(), entry.getValue()));
            }

            // 3. Navigate to actual Single Page App Fragment
            String targetUrl = baseUrl + "/#Page:My_Attendance"; 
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

            // Wait a brief moment for dynamic inline rendering post-table tag insertion
            Thread.sleep(2000);

            // 5. Extract OuterHTML to pass into JSoup
            String pageSource = driver.getPageSource();
            Document doc = Jsoup.parse(pageSource);

            return parseAttendanceData(doc);

        } catch (SessionExpiredException | PortalAuthException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error spanning Selenium for Attendance {}: {}", username, e.getMessage());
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

    private AttendanceAnalyticsResponse parseAttendanceData(Document doc) {
        List<AttendanceSubjectDTO> subjects = new ArrayList<>();
        List<TestPerformanceDTO> tests = new ArrayList<>();
        double totalPercentageSum = 0;
        int count = 0;

        Elements rows = doc.select("table:eq(0) tr:gt(0)"); 

        for (Element row : rows) {
            Elements cells = row.select("td");
            if (cells.size() < 9) continue; 

            try {
                String courseCode = cells.get(0).text().trim().replaceAll("(?i)\\s*regular\\s*", ""); // Strip 'Regular' text
                String courseTitle = cells.get(1).text().trim();
                String category = cells.get(2).text().trim();
                String facultyName = cells.get(3).text().trim();
                String slot = cells.get(4).text().trim();
                String roomNo = cells.get(5).text().trim();
                int hoursConducted = parseIntSafe(cells.get(6).text());
                int hoursAbsent = parseIntSafe(cells.get(7).text());
                
                double attendancePercentage = 0.0;
                if (hoursConducted > 0) {
                    attendancePercentage = ((double) (hoursConducted - hoursAbsent) / hoursConducted) * 100.0;
                }

                totalPercentageSum += attendancePercentage;
                count++;

                subjects.add(AttendanceSubjectDTO.builder()
                        .courseCode(courseCode)
                        .courseTitle(courseTitle)
                        .category(category)
                        .facultyName(facultyName)
                        .slot(slot)
                        .roomNo(roomNo)
                        .hoursConducted(hoursConducted)
                        .hoursAbsent(hoursAbsent)
                        .attendancePercentage(Math.round(attendancePercentage * 100.0) / 100.0)
                        .build());
            } catch (Exception e) {
                log.warn("Failed parsing attendance row: {}", row.text());
            }
        }

        Elements testRows = doc.select("table:eq(1) tr:gt(0)");
        for (Element row : testRows) {
            Elements cells = row.select("td");
            if (cells.size() < 3) continue;

            try {
                String courseCode = cells.get(0).text().trim();
                String courseType = cells.get(1).text().trim();
                String performanceStr = cells.get(2).text().replace("\n", " ").trim();

                List<TestResultDTO> subjectTests = parseTestPerformance(performanceStr);

                if (!subjectTests.isEmpty()) {
                    tests.add(TestPerformanceDTO.builder()
                            .courseCode(courseCode)
                            .courseType(courseType)
                            .tests(subjectTests)
                            .build());
                }

            } catch (Exception e) {
                 log.warn("Failed parsing test performance row: {}", row.text());
            }
        }

        double overall = count > 0 ? (totalPercentageSum / count) : 0.0;

        return AttendanceAnalyticsResponse.builder()
                .overallPercentage(Math.round(overall * 100.0) / 100.0)
                .attendanceBySubject(subjects)
                .testPerformance(tests)
                .build();
    }

    private List<TestResultDTO> parseTestPerformance(String performanceStr) {
        List<TestResultDTO> results = new ArrayList<>();
        if (performanceStr == null || performanceStr.isEmpty() || performanceStr.equals("-")) return results;
        
        try {
            // Examples: "FT-II/15.00 FT-I/5.00 13.40 3.10" or "FJ-I/15.00 12.38"
            String[] parts = performanceStr.split(" ");
            
            // Loop over tests. Assuming pairs: Name/Total ... (followed by their obtained values below or interlaced)
            // Due to unpredictable spacing in Zoho HTML text conversion, robust fallback matches:
            java.util.regex.Pattern p = java.util.regex.Pattern.compile("([a-zA-Z\\-]+)/([0-9.]+)");
            java.util.regex.Matcher m = p.matcher(performanceStr);
            
            List<String> testNames = new ArrayList<>();
            List<Double> testTotals = new ArrayList<>();
            while (m.find()) {
                testNames.add(m.group(1));
                testTotals.add(parseDoubleSafe(m.group(2)));
            }
            
            // Re-find exactly the remaining decimals which aren't part of the XX/XX match:
            String strippedHeaders = performanceStr.replaceAll("([a-zA-Z\\-]+)/([0-9.]+)", "").trim();
            String[] obtainedStrings = strippedHeaders.split("\\s+");
            List<Double> obtainedVals = new ArrayList<>();
            for(String s : obtainedStrings) {
                 if(!s.isBlank()) obtainedVals.add(parseDoubleSafe(s));
            }
            
            for(int i = 0; i < testNames.size(); i++) {
                double obs = i < obtainedVals.size() ? obtainedVals.get(i) : 0.0;
                results.add(TestResultDTO.builder()
                        .testName(testNames.get(i))
                        .totalMarks(testTotals.get(i))
                        .obtainedMarks(obs).build());
            }
        } catch (Exception e) {
           log.warn("Test parsing regex failed for: {}", performanceStr);
        }
        return results;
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

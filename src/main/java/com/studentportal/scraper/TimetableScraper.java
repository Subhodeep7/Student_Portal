package com.studentportal.scraper;

import com.studentportal.entity.Student;
import com.studentportal.entity.TimetableSlot;
import com.studentportal.exception.PortalAuthException;
import com.studentportal.exception.ScrapingException;
import com.studentportal.exception.SessionExpiredException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Scrapes timetable data from the student portal.
 *
 * <p>Uses the full Selenium-captured cookie map from Redis.
 * On session expiry automatically re-logs in and retries once.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimetableScraper {

    private final LoginScraper loginScraper;

    @Value("${portal.base-url}")          private String baseUrl;
    @Value("${portal.endpoints.timetable}") private String timetablePath;
    @Value("${portal.selectors.timetable-table}") private String tableRowSelector;
    @Value("${scraper.user-agent}")       private String userAgent;
    @Value("${scraper.connect-timeout}")  private int connectTimeout;

    @Retryable(
            retryFor = {ScrapingException.class},
            maxAttemptsExpression = "${scraper.retry.max-attempts}",
            backoff = @Backoff(
                    delayExpression = "${scraper.retry.initial-interval}",
                    multiplierExpression = "${scraper.retry.multiplier}",
                    maxDelayExpression = "${scraper.retry.max-interval}"
            )
    )
    public List<TimetableSlot> scrapeTimetable(String username, Student student) {
        log.info("Scraping timetable for user: {}", username);

        Map<String, String> cookies = loginScraper.getCookies(username);
        if (cookies.isEmpty()) {
            throw new SessionExpiredException("No active session for user: " + username);
        }

        return doScrape(username, cookies, student, false);
    }

    // ── Private ────────────────────────────────────────────────────────────────

    private List<TimetableSlot> doScrape(String username,
                                          Map<String, String> cookies,
                                          Student student,
                                          boolean isRetry) {
        try {
            String url = baseUrl + timetablePath;
            Connection.Response response = Jsoup.connect(url)
                    .userAgent(userAgent)
                    .timeout(connectTimeout)
                    .cookies(cookies)
                    .header("Referer", baseUrl)
                    .header("Origin", baseUrl)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.5")
                    .ignoreHttpErrors(true)
                    .followRedirects(true)
                    .method(Connection.Method.GET)
                    .execute();

            String finalUrl = response.url().toString();
            if (isSessionExpired(finalUrl)) {
                if (isRetry) {
                    loginScraper.invalidateSession(username);
                    throw new SessionExpiredException("Session expired (after relogin) for user: " + username);
                }
                log.warn("Session expired for {}, triggering re-login...", username);
                Map<String, String> freshCookies = loginScraper.relogin(username);
                return doScrape(username, freshCookies, student, true);
            }

            Document doc = response.parse();
            return parseTimetableTable(doc, student);

        } catch (SessionExpiredException | PortalAuthException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error scraping timetable for {}: {}", username, e.getMessage());
            throw new ScrapingException("Failed to scrape timetable: " + e.getMessage(), e);
        }
    }

    private boolean isSessionExpired(String url) {
        return url.contains("login") || url.contains("accounts.zoho") || url.contains("signin");
    }

    private List<TimetableSlot> parseTimetableTable(Document doc, Student student) {
        List<TimetableSlot> slots = new ArrayList<>();
        Elements rows = doc.select(tableRowSelector);

        for (Element row : rows) {
            Elements cells = row.select("td");
            if (cells.size() < 5) continue;

            try {
                int dayOfWeek = parseDayOfWeek(cells.get(0).text());
                int period    = parseIntSafe(cells.get(1).text());
                String code   = cells.get(2).text().trim();
                String name   = cells.get(3).text().trim();
                String room   = cells.get(4).text().trim();
                LocalTime start = parseTime(cells.size() > 5 ? cells.get(5).text() : null);
                LocalTime end   = parseTime(cells.size() > 6 ? cells.get(6).text() : null);

                slots.add(TimetableSlot.builder()
                        .student(student)
                        .dayOfWeek(dayOfWeek)
                        .period(period)
                        .subjectCode(code)
                        .subjectName(name)
                        .room(room)
                        .startTime(start)
                        .endTime(end)
                        .build());
            } catch (Exception e) {
                log.warn("Could not parse timetable row: {}", row.text());
            }
        }

        log.info("Parsed {} timetable slots", slots.size());
        return slots;
    }

    private int parseDayOfWeek(String day) {
        return switch (day.trim().toLowerCase()) {
            case "monday",    "mon" -> 1;
            case "tuesday",   "tue" -> 2;
            case "wednesday", "wed" -> 3;
            case "thursday",  "thu" -> 4;
            case "friday",    "fri" -> 5;
            case "saturday",  "sat" -> 6;
            case "sunday",    "sun" -> 7;
            default -> { try { yield Integer.parseInt(day.trim()); } catch (Exception e) { yield 1; } }
        };
    }

    private int parseIntSafe(String val) {
        try { return Integer.parseInt(val.replaceAll("[^0-9]", "").trim()); }
        catch (Exception e) { return 0; }
    }

    private LocalTime parseTime(String val) {
        if (val == null || val.isBlank()) return null;
        try { return LocalTime.parse(val.trim()); }
        catch (Exception e) { return null; }
    }
}

# Student Portal Analytics — Spring Boot Backend Walkthrough

## What Was Built

A complete production-grade Java 17 / Spring Boot 3 backend that:
1. Logs into a student portal (SRM Academia-style) using Jsoup, with Selenium headless Chrome fallback
2. Scrapes attendance, marks, and timetable data with retry logic
3. Calculates rich analytics (safe bunks, CGPA, grade mapping, predictions)
4. Exposes JWT-secured REST APIs with Redis caching and rate limiting
5. Runs everything in Docker with health checks

---

## Project Structure

```
StudentApp/
├── pom.xml                                   # All dependencies
├── Dockerfile                                # Multi-stage build, Alpine + Chromium
├── docker-compose.yml                        # App + MySQL + Redis
├── .env.example                              # Secret template (never commit .env)
└── src/main/
    ├── resources/
    │   ├── application.yml                   # All config via env vars
    │   └── db/migration/V1__init_schema.sql  # Flyway schema
    └── java/com/studentportal/
        ├── StudentPortalApplication.java
        ├── entity/         Student, Subject, AttendanceRecord, MarkRecord, TimetableSlot
        ├── repository/     5 Spring Data JPA repositories
        ├── exception/      GlobalExceptionHandler + 4 custom exceptions
        ├── security/       JwtTokenProvider, AesEncryptionService, JwtAuthFilter,
        │                   RateLimitingFilter, CustomUserDetailsService
        ├── config/         SecurityConfig, RedisConfig
        ├── scraper/        LoginScraper, SeleniumFallback, AttendanceScraper,
        │                   MarksScraper, TimetableScraper
        ├── service/        AnalyticsService, StudentDataService, AuthService
        ├── controller/     AuthController, AttendanceController, MarksController,
        │                   TimetableController, FacultyController
        ├── scheduler/      DataRefreshScheduler
        ├── config/         SecurityConfig, RedisConfig, OpenApiConfig
        └── dto/            8 DTOs (request/response objects)
├── src/test/java/com/studentportal/
│   ├── service/        AnalyticsServiceTest
│   └── controller/     AttendanceControllerTest
```

---

## API Endpoints & Example Responses

### `POST /api/auth/login`
**Rate limited:** 10 requests / 15 min per IP

**Request:**
```json
{ "username": "RA2111003010001", "password": "myPortalPassword" }
```
**Response `200 OK`:**
```json
{
  "accessToken":  "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "accessTokenExpiresIn":  3600,
  "refreshTokenExpiresIn": 604800,
  "username": "RA2111003010001",
  "name": "John Doe"
}
```
**Response `429 Too Many Requests`:**
```json
{
  "status": 429,
  "error": "Too Many Requests",
  "message": "Login rate limit exceeded. Try again after 15 minutes.",
  "timestamp": "2026-03-16T02:20:00"
}
```

---

### `GET /api/attendance/analytics`
**Header:** `Authorization: Bearer <accessToken>`

**Response `200 OK`:**
```json
{
  "studentName": "John Doe",
  "rollNo": "RA2111003010001",
  "overallAttendancePercent": 78.50,
  "subjects": [
    {
      "subjectCode": "21CSC101J",
      "subjectName": "Problem Solving and Object Oriented Programming",
      "faculty": "Dr. A. Kumar",
      "attended": 42,
      "total": 52,
      "percentage": 80.77,
      "safeBunks": 3,
      "classesNeededToRecover": 0,
      "predictedEndSemesterPercent": 87.34,
      "status": "SAFE"
    },
    {
      "subjectCode": "21MAB101T",
      "subjectName": "Calculus and its Applications",
      "faculty": "Dr. B. Sharma",
      "attended": 30,
      "total": 45,
      "percentage": 66.67,
      "safeBunks": 0,
      "classesNeededToRecover": 12,
      "predictedEndSemesterPercent": 77.78,
      "status": "DANGER"
    }
  ]
}
```

> **Status legend:** `SAFE` ≥85% | `BORDERLINE` 75–84% | `DANGER` 60–74% | `CRITICAL` <60%

---

### `GET /api/marks/grades`
**Header:** `Authorization: Bearer <accessToken>`

**Response `200 OK`:**
```json
{
  "studentName": "John Doe",
  "rollNo": "RA2111003010001",
  "program": "B.Tech CSE",
  "semester": 3,
  "cgpa": 8.45,
  "subjects": [
    {
      "subjectCode": "21CSC101J",
      "subjectName": "Problem Solving and OOP",
      "faculty": "Dr. A. Kumar",
      "credits": 4,
      "cat1": 42.0,
      "cat2": 44.0,
      "modelExam": 65.0,
      "finalExam": 72.0,
      "total": 83.5,
      "grade": "A+",
      "gradePoint": 9.0
    },
    {
      "subjectCode": "21MAB101T",
      "subjectName": "Calculus and its Applications",
      "faculty": "Dr. B. Sharma",
      "credits": 4,
      "cat1": 35.0,
      "cat2": 38.0,
      "modelExam": 52.0,
      "finalExam": 60.0,
      "total": 71.5,
      "grade": "A",
      "gradePoint": 8.0
    }
  ]
}
```

> **Grade mapping:** O(≥90, 10pts) → A+(≥80, 9pts) → A(≥70, 8pts) → B+(≥60, 7pts) → B(≥50, 6pts) → F(<50, 0pts)

---

### `GET /api/timetable/today`
**Header:** `Authorization: Bearer <accessToken>`

**Response `200 OK`:**
```json
[
  {
    "period": 1,
    "subjectCode": "21CSC101J",
    "subjectName": "Problem Solving and OOP",
    "room": "AB1-301",
    "startTime": "08:00",
    "endTime": "08:50"
  },
  {
    "period": 2,
    "subjectCode": "21MAB101T",
    "subjectName": "Calculus and its Applications",
    "room": "AB2-105",
    "startTime": "09:00",
    "endTime": "09:50"
  }
]
```

---

### `GET /api/faculty`
... (existing entries)

---

## API Documentation (Swagger)

The project now includes **SpringDoc OpenAPI** (Swagger). When the application is running, you can access the interactive documentation at:

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

The Swagger UI is configured to handle **JWT Bearer Authentication**. Use the "Authorize" button to enter your `accessToken`.

---

## Testing & Quality Assurance

A robust testing suite has been added to ensure calculation accuracy and API reliability.

### 1. Unit Tests
- **AnalyticsServiceTest**: Verifies core business logic:
    - Safe bunks calculation
    - Attendance recovery calculation
    - CGPA calculation with weighted credits
    - Year-end predictions

### 2. Integration Tests
- **AttendanceControllerTest**: Uses `MockMvc` and an in-memory H2 database to verify:
    - Authenticated access to `/api/attendance/analytics`
    - JSON response structure
    - Proper mocking of external dependencies (Scrapers, Redis)

### Running Tests
```bash
mvn test
```

## Running the Application

### 1. Generate Secrets
```bash
# JWT secret (min 64 chars base64)
openssl rand -base64 64

# AES-256 encryption key (32 bytes)
openssl rand -base64 32
```

### 2. Configure `.env`
```bash
cp .env.example .env
# Fill in all CHANGE_ME values, PORTAL_BASE_URL, and generated keys
```

### 3. Docker (Recommended)
```bash
cd C:\Users\mitra\Desktop\StudentApp
docker-compose up --build -d
docker-compose ps              # all 3 services should be healthy
```

### 4. Local dev (requires MySQL + Redis running)
```bash
mvn clean package -DskipTests
java -jar target/student-portal-analytics-1.0.0.jar
```

---

## Security Properties Verified

| Property | Implementation |
|---|---|
| Credentials in logs | ❌ Never — password masked in all log calls |
| Credentials in API responses | ❌ Never — `encryptedPassword` not in any DTO |
| Portal session storage | ✅ AES-256-GCM encrypted, stored in Redis with 2h TTL |
| Token type | ✅ Refresh tokens rejected by `/api/**` (only access tokens accepted) |
| Rate limiting | ✅ 10 login attempts / 15 min per IP (Redis counter) |
| All secrets | ✅ Environment variables only, [.env.example](file:///C:/Users/mitra/Desktop/StudentApp/.env.example) template provided |
| Stack traces | ❌ Never exposed — [GlobalExceptionHandler](file:///C:/Users/mitra/Desktop/StudentApp/src/main/java/com/studentportal/exception/GlobalExceptionHandler.java#16-103) strips them |

---

## Configuration: Portal Selectors

Portal HTML structures vary. All selectors and endpoint paths are externalized to [application.yml](file:///C:/Users/mitra/Desktop/StudentApp/src/main/resources/application.yml) and read from environment variables. Look for `# CONFIGURE THIS` comments in:

- [application.yml](file:///C:/Users/mitra/Desktop/StudentApp/src/main/resources/application.yml) — URL paths and CSS selectors
- [AttendanceScraper.java](file:///C:/Users/mitra/Desktop/StudentApp/src/main/java/com/studentportal/scraper/AttendanceScraper.java) — column index mapping
- [MarksScraper.java](file:///C:/Users/mitra/Desktop/StudentApp/src/main/java/com/studentportal/scraper/MarksScraper.java) — column index mapping
- [TimetableScraper.java](file:///C:/Users/mitra/Desktop/StudentApp/src/main/java/com/studentportal/scraper/TimetableScraper.java) — row parsing
- [SeleniumFallback.java](file:///C:/Users/mitra/Desktop/StudentApp/src/main/java/com/studentportal/scraper/SeleniumFallback.java) — form element IDs

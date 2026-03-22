# ──────────────────────────────────────────────────────────────────────────────
# Multi-stage Dockerfile
# Stage 1: Build with Maven on Alpine (fast, small builder)
# Stage 2: Debian runtime with Google Chrome (glibc — required for WSL2/Selenium)
# ──────────────────────────────────────────────────────────────────────────────

# ───── Stage 1: Build ─────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /build

COPY pom.xml .
RUN apk add --no-cache maven && mvn dependency:go-offline -q

COPY src/ src/
RUN mvn clean package -Dmaven.test.skip=true -q

# ───── Stage 2: Runtime (Debian + Google Chrome) ─────────────────────────────
# Using Debian instead of Alpine because:
#   - Chromium from Alpine is musl-libc compiled and CRASHES on WSL2
#   - Google Chrome (deb) uses glibc and works correctly on all Linux hosts
FROM eclipse-temurin:17-jre-jammy AS runtime

WORKDIR /app

# Install Chrome dependencies + Chrome stable
RUN apt-get update && apt-get install -y --no-install-recommends \
    wget \
    curl \
    gnupg \
    ca-certificates \
    fonts-liberation \
    libasound2 \
    libatk-bridge2.0-0 \
    libatk1.0-0 \
    libc6 \
    libcairo2 \
    libcups2 \
    libdbus-1-3 \
    libexpat1 \
    libfontconfig1 \
    libgbm1 \
    libgcc1 \
    libglib2.0-0 \
    libgtk-3-0 \
    libnspr4 \
    libnss3 \
    libpango-1.0-0 \
    libpangocairo-1.0-0 \
    libstdc++6 \
    libx11-6 \
    libx11-xcb1 \
    libxcb1 \
    libxcomposite1 \
    libxcursor1 \
    libxdamage1 \
    libxext6 \
    libxfixes3 \
    libxi6 \
    libxrandr2 \
    libxrender1 \
    libxss1 \
    libxtst6 \
    lsb-release \
    xdg-utils \
    unzip \
    xvfb \
    dbus-x11 \
    && wget -q -O /tmp/chrome.deb \
       "https://dl.google.com/linux/direct/google-chrome-stable_current_amd64.deb" \
    && apt-get install -y /tmp/chrome.deb \
    && rm /tmp/chrome.deb \
    && rm -rf /var/lib/apt/lists/*

# Google Chrome installs ChromeDriver via Chrome for Testing — also grab it
RUN CHROME_VERSION=$(google-chrome --version | awk '{print $3}') \
    && echo "Chrome version: $CHROME_VERSION" \
    && wget -q -O /tmp/chromedriver.zip \
       "https://storage.googleapis.com/chrome-for-testing-public/${CHROME_VERSION}/linux64/chromedriver-linux64.zip" \
    && unzip /tmp/chromedriver.zip -d /tmp/ \
    && mv /tmp/chromedriver-linux64/chromedriver /usr/bin/chromedriver \
    && chmod +x /usr/bin/chromedriver \
    && rm -rf /tmp/chromedriver* \
    && chromedriver --version

ENV CHROMIUM_BIN=/usr/bin/google-chrome
ENV CHROMEDRIVER_PATH=/usr/bin/chromedriver
ENV DISPLAY=:99
ENV QT_QPA_PLATFORM=offscreen

# Non-root user
RUN groupadd -r appgroup && \
    useradd -r -g appgroup -d /home/appuser -m appuser && \
    chmod 755 /home/appuser

COPY --from=builder /build/target/student-portal-analytics-*.jar app.jar
RUN chown appuser:appgroup app.jar
USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-Dwebdriver.chrome.driver=/usr/bin/chromedriver", \
  "-jar", "app.jar"]

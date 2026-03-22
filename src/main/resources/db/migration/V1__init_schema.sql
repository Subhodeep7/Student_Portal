-- V1: Initial Schema
-- Student Portal Analytics Database

CREATE TABLE IF NOT EXISTS students (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(100) NOT NULL UNIQUE,
    encrypted_password VARCHAR(512) NOT NULL,
    name          VARCHAR(200),
    roll_no       VARCHAR(50),
    program       VARCHAR(100),
    semester      INT,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    last_login    DATETIME,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_students_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS subjects (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id    BIGINT NOT NULL,
    code          VARCHAR(50) NOT NULL,
    name          VARCHAR(200) NOT NULL,
    faculty       VARCHAR(200),
    credits       INT NOT NULL DEFAULT 0,
    total_classes INT NOT NULL DEFAULT 0,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_student_subject (student_id, code),
    CONSTRAINT fk_subjects_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    INDEX idx_subjects_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS attendance_records (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    subject_id    BIGINT NOT NULL UNIQUE,
    attended      INT NOT NULL DEFAULT 0,
    total         INT NOT NULL DEFAULT 0,
    percentage    DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    last_updated  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_attendance_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS mark_records (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    subject_id    BIGINT NOT NULL UNIQUE,
    cat1          DECIMAL(5,2),
    cat2          DECIMAL(5,2),
    model_exam    DECIMAL(5,2),
    final_exam    DECIMAL(5,2),
    total         DECIMAL(5,2),
    grade         VARCHAR(5),
    grade_point   DECIMAL(4,2),
    last_updated  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_marks_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS timetable_slots (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id    BIGINT NOT NULL,
    day_of_week   INT NOT NULL COMMENT '1=Monday, 7=Sunday',
    period        INT NOT NULL,
    subject_code  VARCHAR(50),
    subject_name  VARCHAR(200),
    room          VARCHAR(50),
    start_time    TIME,
    end_time      TIME,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_timetable_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    INDEX idx_timetable_student_day (student_id, day_of_week)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
--  ExamEase – Smart Exam Preparation and Study Planner
--  Database schema (MySQL 8.0+ / 9.x)
--  Run this file in MySQL Workbench or:  mysql -u root -p < schema.sql
-- =====================================================================

DROP DATABASE IF EXISTS examease_db;
CREATE DATABASE examease_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE examease_db;

-- ---------------------------------------------------------------------
-- 1. users  (student accounts)
-- ---------------------------------------------------------------------
CREATE TABLE users (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  full_name    VARCHAR(100) NOT NULL,
  email        VARCHAR(150) NOT NULL,
  password     VARCHAR(255) NOT NULL,          -- BCrypt hash (60 chars)
  phone        VARCHAR(20)  DEFAULT NULL,
  college      VARCHAR(150) DEFAULT NULL,
  course       VARCHAR(100) DEFAULT NULL,
  created_at   DATETIME(6)  NOT NULL,
  updated_at   DATETIME(6)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. subjects  (syllabus + preparation data owned by one student)
-- ---------------------------------------------------------------------
CREATE TABLE subjects (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  user_id             BIGINT       NOT NULL,
  subject_name        VARCHAR(120) NOT NULL,
  subject_code        VARCHAR(30)  NOT NULL,
  importance          VARCHAR(20)  NOT NULL,   -- HIGH / MEDIUM / LOW
  difficulty          VARCHAR(20)  NOT NULL,   -- EASY / MODERATE / DIFFICULT
  total_chapters      INT          NOT NULL DEFAULT 0,
  completed_chapters  INT          NOT NULL DEFAULT 0,
  confidence_level    INT          NOT NULL DEFAULT 3,  -- 1..5
  expected_study_hours DOUBLE      NOT NULL DEFAULT 0,
  created_at          DATETIME(6)  NOT NULL,
  updated_at          DATETIME(6)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_subject_user_code (user_id, subject_code),
  KEY idx_subject_user (user_id),
  CONSTRAINT fk_subject_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. exams  (one exam per subject, owned through subjects.user_id)
-- ---------------------------------------------------------------------
CREATE TABLE exams (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  subject_id  BIGINT       NOT NULL,
  exam_date   DATE         NOT NULL,
  start_time  TIME         NOT NULL,
  end_time    TIME         NOT NULL,
  venue       VARCHAR(150) DEFAULT NULL,
  notes       VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam_subject (subject_id),
  KEY idx_exam_date (exam_date),
  CONSTRAINT fk_exam_subject FOREIGN KEY (subject_id)
    REFERENCES subjects (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. student_preferences  (one row per student)
-- ---------------------------------------------------------------------
CREATE TABLE student_preferences (
  id                        BIGINT      NOT NULL AUTO_INCREMENT,
  user_id                   BIGINT      NOT NULL,
  daily_study_hours         DOUBLE      NOT NULL DEFAULT 5,
  weekend_study_hours       DOUBLE      NOT NULL DEFAULT 6,
  preferred_start_time      TIME        NOT NULL DEFAULT '08:00:00',
  preferred_end_time        TIME        NOT NULL DEFAULT '22:00:00',
  session_length_minutes    INT         NOT NULL DEFAULT 60,
  break_duration_minutes    INT         NOT NULL DEFAULT 15,
  revision_days_before_exam INT         NOT NULL DEFAULT 2,
  include_weekends          BOOLEAN     NOT NULL DEFAULT TRUE,
  reminder_minutes_before   INT         NOT NULL DEFAULT 30,
  notifications_enabled     BOOLEAN     NOT NULL DEFAULT TRUE,
  preferred_study_period    VARCHAR(20) NOT NULL DEFAULT 'MORNING',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pref_user (user_id),
  CONSTRAINT fk_pref_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 5. chapters  (syllabus checklist for a subject)
-- ---------------------------------------------------------------------
CREATE TABLE chapters (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  subject_id     BIGINT       NOT NULL,
  chapter_number INT          NOT NULL,
  title          VARCHAR(150) NOT NULL,
  completed      BOOLEAN      NOT NULL DEFAULT FALSE,
  completed_at   DATETIME(6)  DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_chapter_subject_number (subject_id, chapter_number),
  CONSTRAINT fk_chapter_subject FOREIGN KEY (subject_id)
    REFERENCES subjects (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. study_sessions  (generated + personal timetable slots)
-- ---------------------------------------------------------------------
CREATE TABLE study_sessions (
  id                BIGINT      NOT NULL AUTO_INCREMENT,
  user_id           BIGINT      NOT NULL,
  subject_id        BIGINT      DEFAULT NULL,
  session_date      DATE        NOT NULL,
  start_time        TIME        NOT NULL,
  end_time          TIME        NOT NULL,
  duration_minutes  INT         NOT NULL,
  session_type      VARCHAR(20) NOT NULL,      -- STUDY / REVISION / PERSONAL / BREAK
  status            VARCHAR(20) NOT NULL,      -- PLANNED / COMPLETED / SKIPPED / MISSED
  auto_generated    BOOLEAN     NOT NULL DEFAULT FALSE,
  notes             VARCHAR(255) DEFAULT NULL,
  created_at        DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_session_user_date (user_id, session_date),
  KEY idx_session_subject (subject_id),
  CONSTRAINT fk_session_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_session_subject FOREIGN KEY (subject_id)
    REFERENCES subjects (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 7. study_progress  (daily study log used by charts / reports)
-- ---------------------------------------------------------------------
CREATE TABLE study_progress (
  id                 BIGINT NOT NULL AUTO_INCREMENT,
  user_id            BIGINT NOT NULL,
  subject_id         BIGINT DEFAULT NULL,
  progress_date      DATE   NOT NULL,
  hours_studied      DOUBLE NOT NULL DEFAULT 0,
  chapters_completed INT    NOT NULL DEFAULT 0,
  notes              VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_progress_user_subject_date (user_id, subject_id, progress_date),
  KEY idx_progress_user_date (user_id, progress_date),
  CONSTRAINT fk_progress_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_progress_subject FOREIGN KEY (subject_id)
    REFERENCES subjects (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. notifications
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL,
  title       VARCHAR(150) NOT NULL,
  message     VARCHAR(500) NOT NULL,
  type        VARCHAR(30)  NOT NULL,   -- EXAM_REMINDER / SESSION_REMINDER / DAILY_TARGET / REVISION_REMINDER / RECOMMENDATION
  dedupe_key  VARCHAR(120) NOT NULL,
  is_read     BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at  DATETIME(6)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_notification_dedupe (user_id, dedupe_key),
  KEY idx_notification_user (user_id, is_read),
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Done. ExamEase schema is ready.

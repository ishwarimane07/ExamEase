-- =====================================================================
--  ExamEase - sample / demo data
--  Run AFTER schema.sql:
--    mysql -u root -p examease_db < sample_data.sql
--
--  Demo login:
--    Email:    demo@examease.com
--    Password: demo123
--
--  Exam dates are calculated from CURDATE(), so the demo keeps working
--  whenever you run it. After inserting the data, log in and click
--  "Generate timetable" to create the study plan.
-- =====================================================================

USE examease_db;

-- Remove an older copy of the demo account. Foreign keys cascade, so the
-- account's subjects, exams, chapters, sessions, progress and reminders
-- are removed automatically.
DELETE FROM users WHERE email = 'demo@examease.com';

-- ---------------------------------------------------------------------
-- 1. Demo student (BCrypt hash of "demo123")
-- ---------------------------------------------------------------------
INSERT INTO users (full_name, email, password, phone, college, course, created_at, updated_at)
VALUES ('Demo Student', 'demo@examease.com',
        '$2a$10$esm.aWW2tqr4i28QmTX3I.7N0PbVmdh91SXgA7VuO2kyZ8O4AxoKK',
        '9876543210', 'Demo Institute of Technology', 'B.Tech CSE',
        NOW(6), NOW(6));

SET @uid = LAST_INSERT_ID();

-- ---------------------------------------------------------------------
-- 2. Study preferences
-- ---------------------------------------------------------------------
INSERT INTO student_preferences
  (user_id, daily_study_hours, weekend_study_hours, preferred_start_time,
   preferred_end_time, session_length_minutes, break_duration_minutes,
   revision_days_before_exam, include_weekends, reminder_minutes_before,
   notifications_enabled, preferred_study_period)
VALUES
  (@uid, 5.0, 6.0, '08:00:00', '22:00:00', 60, 15, 3, TRUE, 30, TRUE, 'MORNING');

-- ---------------------------------------------------------------------
-- 3. Subjects
-- ---------------------------------------------------------------------
INSERT INTO subjects
  (user_id, subject_name, subject_code, importance, difficulty, total_chapters,
   completed_chapters, confidence_level, expected_study_hours, created_at, updated_at)
VALUES
  (@uid, 'Data Structures', 'CS201', 'HIGH', 'DIFFICULT', 10, 4, 3, 30, NOW(6), NOW(6));
SET @s1 = LAST_INSERT_ID();

INSERT INTO subjects
  (user_id, subject_name, subject_code, importance, difficulty, total_chapters,
   completed_chapters, confidence_level, expected_study_hours, created_at, updated_at)
VALUES
  (@uid, 'Database Management', 'CS202', 'HIGH', 'MODERATE', 8, 5, 4, 24, NOW(6), NOW(6));
SET @s2 = LAST_INSERT_ID();

INSERT INTO subjects
  (user_id, subject_name, subject_code, importance, difficulty, total_chapters,
   completed_chapters, confidence_level, expected_study_hours, created_at, updated_at)
VALUES
  (@uid, 'Operating Systems', 'CS203', 'MEDIUM', 'DIFFICULT', 9, 2, 2, 28, NOW(6), NOW(6));
SET @s3 = LAST_INSERT_ID();

INSERT INTO subjects
  (user_id, subject_name, subject_code, importance, difficulty, total_chapters,
   completed_chapters, confidence_level, expected_study_hours, created_at, updated_at)
VALUES
  (@uid, 'Computer Networks', 'CS204', 'LOW', 'EASY', 6, 3, 4, 16, NOW(6), NOW(6));
SET @s4 = LAST_INSERT_ID();

-- ---------------------------------------------------------------------
-- 4. Chapter checklist
-- ---------------------------------------------------------------------
INSERT INTO chapters (subject_id, chapter_number, title, completed, completed_at) VALUES
  (@s1, 1, 'Arrays and Strings', TRUE, NOW(6)),
  (@s1, 2, 'Linked Lists', TRUE, NOW(6)),
  (@s1, 3, 'Stacks and Queues', TRUE, NOW(6)),
  (@s1, 4, 'Trees', TRUE, NOW(6)),
  (@s1, 5, 'Graphs', FALSE, NULL),
  (@s1, 6, 'Hashing', FALSE, NULL),
  (@s1, 7, 'Heaps', FALSE, NULL),
  (@s1, 8, 'Sorting', FALSE, NULL),
  (@s1, 9, 'Dynamic Programming', FALSE, NULL),
  (@s1, 10, 'Greedy Algorithms', FALSE, NULL),
  (@s2, 1, 'ER Model', TRUE, NOW(6)),
  (@s2, 2, 'Relational Model', TRUE, NOW(6)),
  (@s2, 3, 'SQL Basics', TRUE, NOW(6)),
  (@s2, 4, 'Joins', TRUE, NOW(6)),
  (@s2, 5, 'Normalization', TRUE, NOW(6)),
  (@s2, 6, 'Transactions', FALSE, NULL),
  (@s2, 7, 'Indexing', FALSE, NULL),
  (@s2, 8, 'Query Optimization', FALSE, NULL),
  (@s3, 1, 'OS Introduction', TRUE, NOW(6)),
  (@s3, 2, 'Processes', TRUE, NOW(6)),
  (@s3, 3, 'Threads', FALSE, NULL),
  (@s3, 4, 'CPU Scheduling', FALSE, NULL),
  (@s3, 5, 'Synchronization', FALSE, NULL),
  (@s3, 6, 'Deadlocks', FALSE, NULL),
  (@s3, 7, 'Memory Management', FALSE, NULL),
  (@s3, 8, 'Virtual Memory', FALSE, NULL),
  (@s3, 9, 'File Systems', FALSE, NULL),
  (@s4, 1, 'Network Models', TRUE, NOW(6)),
  (@s4, 2, 'Physical Layer', TRUE, NOW(6)),
  (@s4, 3, 'Data Link Layer', TRUE, NOW(6)),
  (@s4, 4, 'MAC', FALSE, NULL),
  (@s4, 5, 'Network Layer', FALSE, NULL),
  (@s4, 6, 'Transport Layer', FALSE, NULL);

-- ---------------------------------------------------------------------
-- 5. Exams (relative to today)
-- ---------------------------------------------------------------------
INSERT INTO exams (subject_id, exam_date, start_time, end_time, venue, notes) VALUES
  (@s1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), '09:00:00', '12:00:00', 'Hall A', 'Semester end examination'),
  (@s2, DATE_ADD(CURDATE(), INTERVAL 19 DAY), '09:00:00', '12:00:00', 'Hall B', 'Semester end examination'),
  (@s3, DATE_ADD(CURDATE(), INTERVAL 27 DAY), '14:00:00', '17:00:00', 'Hall A', 'Semester end examination'),
  (@s4, DATE_ADD(CURDATE(), INTERVAL 35 DAY), '09:00:00', '12:00:00', 'Hall C', 'Semester end examination');

-- ---------------------------------------------------------------------
-- 6. Study log (used by progress charts)
-- ---------------------------------------------------------------------
INSERT INTO study_progress
  (user_id, subject_id, progress_date, hours_studied, chapters_completed, notes)
VALUES
  (@uid, @s1, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 2.0, 1, 'Finished trees and practice questions'),
  (@uid, @s2, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 1.5, 0, 'Revised normalization'),
  (@uid, @s3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 1.0, 1, 'Process scheduling basics'),
  (@uid, @s1, CURDATE(), 2.5, 0, 'Graph traversal practice');

-- ---------------------------------------------------------------------
-- 7. Two completed personal sessions (dashboard / streak demo)
-- ---------------------------------------------------------------------
INSERT INTO study_sessions
  (user_id, subject_id, session_date, start_time, end_time, duration_minutes,
   session_type, status, auto_generated, notes, created_at)
VALUES
  (@uid, @s2, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00', '19:00:00', 60,
   'STUDY', 'COMPLETED', FALSE, 'Revised SQL joins', NOW(6)),
  (@uid, @s1, CURDATE(), '07:00:00', '08:00:00', 60,
   'STUDY', 'COMPLETED', FALSE, 'Warm-up: graph terminology', NOW(6));

-- ---------------------------------------------------------------------
-- 8. Notifications
-- ---------------------------------------------------------------------
INSERT INTO notifications (user_id, title, message, type, dedupe_key, is_read, created_at) VALUES
  (@uid, 'Your first exam is coming up',
   'Data Structures is 12 days away. Generate your timetable and start with the highest-priority chapters.',
   'EXAM_REMINDER', 'demo-exam-reminder', FALSE, NOW(6)),
  (@uid, 'Daily study target',
   'Your target is 5 focused hours today. Small consistent blocks beat last-minute cramming.',
   'DAILY_TARGET', 'demo-daily-target', FALSE, NOW(6)),
  (@uid, 'Welcome to ExamEase',
   'Add subjects and exam dates, then generate a personalised plan. We will keep it balanced with revision and breaks.',
   'RECOMMENDATION', 'demo-welcome', TRUE, NOW(6));

-- Done. Log in with demo@examease.com / demo123.

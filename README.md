# ExamEase - Smart Exam Preparation and Study Planner

ExamEase is a full-stack study planner that builds a **realistic, exam-aware timetable** instead of dividing study hours equally between subjects. It considers exam dates, subject importance and difficulty, syllabus completion, confidence, available daily hours and revision windows.

**Stack:** Java 17, Spring Boot 3.5, Spring MVC, Spring Data JPA, Hibernate, Spring Security + JWT, MySQL, Maven, React 18, Vite, Axios, Recharts, OpenPDF.

---

## 1. What the application does

| Module | What it does |
|---|---|
| Authentication | Register, login, JWT session, BCrypt password storage, profile and password change |
| Exam management | Add/edit/delete exams with date, time, venue and countdown; one exam per subject |
| Subject preparation | Importance, difficulty, chapters, confidence, expected hours, preparation percentage |
| Intelligent timetable | Weighted priority engine and day-by-day scheduler with breaks and revision windows |
| Daily timetable | Today's sessions, tick complete, skip, reschedule, add personal study, delete |
| Weekly calendar | Seven-day plan with planned/completed minutes and day-by-day sessions |
| Dashboard | Next exam, preparation, today's plan, completed hours, study streak, weekly chart |
| Progress | Overall preparation, subject progress, study log, weekly productivity |
| Recommendations | Rule-based, explainable study advice generated from the student's own data |
| Notifications | Exam, session, daily target and recommendation reminders with read/unread state |
| PDF | Download the daily timetable or the complete plan as a PDF |
| Health | Public `GET /api/health` endpoint for a quick backend check |

Every query is scoped to the logged-in student, so one account cannot read or change another account's data.

---

## 2. Project structure

```
ExamEase/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/examease/
│       │   │   ├── ExamEaseApplication.java
│       │   │   ├── config/          Security, CORS, app configuration
│       │   │   ├── controller/      14 REST controllers
│       │   │   ├── dto/             Request/response records
│       │   │   ├── entity/          8 JPA entities + enums
│       │   │   ├── exception/       Global error handling
│       │   │   ├── repository/      Spring Data JPA repositories
│       │   │   ├── security/        JWT filter, service, current-user helper
│       │   │   └── service/
│       │   │       ├── scheduler/   PriorityCalculator, StudyScheduler, records
│       │   │       └── ...          Business services + PDF + mapper
│       │   └── resources/application.properties
│       └── test/java/com/examease/service/scheduler/
│           ├── StudySchedulerTest.java
│           └── PriorityCalculatorTest.java
├── frontend/
│   ├── package.json
│   ├── vite.config.js
│   └── src/
│       ├── api/          Axios client and PDF download helper
│       ├── components/   Layout, UI, charts, session components
│       ├── context/      Auth and toast providers
│       ├── pages/        12 connected pages
│       ├── App.jsx
│       └── index.css     Complete responsive design system
├── database/
│   ├── schema.sql        8 tables, keys, indexes and foreign keys
│   └── sample_data.sql   Demo student, subjects, chapters, exams, progress
├── postman/
│   └── ExamEase_API_Collection.json
├── .env.example
└── README.md
```

---

## 3. Prerequisites

| Tool | Version used | Check |
|---|---|---|
| JDK | 17+ (tested with JDK 25, compiling to Java 17) | `java -version` |
| Maven | 3.9+ (tested 3.10) | `mvn -version` |
| MySQL Server | 8.0+ (tested 9.6) | service running on port 3306 |
| MySQL Workbench | optional GUI | - |
| Node.js + npm | Node 18+ (tested 24) | `node -v`, `npm -v` |

No Python, Django, Firebase or alternative backend is used.

---

## 4. Database setup

### Option A - MySQL Workbench

1. Open MySQL Workbench and connect to your local server.
2. Open `database/schema.sql` and click **Execute** (lightning icon). This creates `examease_db` and its 8 tables.
3. Open `database/sample_data.sql` and execute it to insert the demo account and data.

> `schema.sql` starts with `DROP DATABASE IF EXISTS examease_db`. Running it again **erases existing data**. Use it for a fresh setup, then run `sample_data.sql`.

### Option B - Command line (Windows CMD)

```cmd
cd "C:\Users\ishwari vijay mane\OneDrive\Documents\Default Project\ExamEase"
"C:\Program Files\MySQL\MySQL Server 9.6\bin\mysql.exe" -u root -p < database\schema.sql
"C:\Program Files\MySQL\MySQL Server 9.6\bin\mysql.exe" -u root -p examease_db < database\sample_data.sql
```

Enter your MySQL root password when prompted (on this machine it is `root`).

Verify:

```cmd
"C:\Program Files\MySQL\MySQL Server 9.6\bin\mysql.exe" -u root -p -e "USE examease_db; SHOW TABLES;"
```

Expected tables: `users`, `subjects`, `exams`, `student_preferences`, `chapters`, `study_sessions`, `study_progress`, `notifications`.

### Database model

| Table | Purpose | Important relationships |
|---|---|---|
| `users` | Student accounts | root owner of all data |
| `subjects` | Syllabus and preparation data | `user_id -> users.id`, cascade delete |
| `exams` | Exam date/time/venue | `subject_id -> subjects.id`, unique one exam per subject |
| `student_preferences` | Daily hours, window, breaks, revision days | one row per user |
| `chapters` | Chapter checklist | `subject_id -> subjects.id`, unique chapter number per subject |
| `study_sessions` | Planned/completed timetable slots | `user_id`, optional `subject_id` |
| `study_progress` | Daily study log used by charts | `user_id`, optional `subject_id` |
| `notifications` | Reminder feed | `user_id`, unique `(user_id, dedupe_key)` |

---

## 5. Configuration

The backend reads environment variables with safe local defaults:

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/examease_db?...` | JDBC URL |
| `DB_USERNAME` | `root` | MySQL user |
| `DB_PASSWORD` | `root` | MySQL password |
| `SERVER_PORT` | `8080` | Backend port |
| `JWT_SECRET` | built-in development secret | JWT signing key, 32+ chars |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime (24 hours) |
| `CORS_ORIGINS` | `http://localhost:5173,...` | Allowed frontend origins |

If your MySQL password is not `root`, set it before starting (CMD):

```cmd
set DB_PASSWORD=your_mysql_password
```

PowerShell:

```powershell
$env:DB_PASSWORD="your_mysql_password"
```

`.env.example` documents all values. Spring Boot does **not** load `.env` automatically; set the variables in the shell or run configuration.

---

## 6. Run the application

### Terminal 1 - backend

```cmd
cd "C:\Users\ishwari vijay mane\OneDrive\Documents\Default Project\ExamEase\backend"
mvn spring-boot:run
```

Wait for:

```
ExamEase backend is running
API base: http://localhost:8080/api
```

Quick check:

```cmd
curl http://localhost:8080/api/health
```

### Terminal 2 - frontend

```cmd
cd "C:\Users\ishwari vijay mane\OneDrive\Documents\Default Project\ExamEase\frontend"
npm install
npm run dev
```

Open **http://localhost:5173**. Vite proxies `/api` to `http://localhost:8080`, so no CORS configuration is needed during development.

### Demo login

```
Email:    demo@examease.com
Password: demo123
```

If you did not run `sample_data.sql`, register a new account and add subjects and exams first.

### Production build

```cmd
cd frontend
npm run build
```

The static build is written to `frontend/dist`. Serve it with any static server and point `/api` to the Spring Boot server.

---

## 7. How the scheduling algorithm works

The scheduling logic is split into small, testable classes:

1. **`PriorityCalculator`** scores every eligible subject for a given day:
   - urgency grows exponentially as the exam approaches;
   - importance weights: HIGH 1.5, MEDIUM 1.0, LOW 0.7;
   - difficulty weights: DIFFICULT 1.4, MODERATE 1.1, EASY 0.9;
   - preparation gap: less prepared subjects score higher;
   - confidence gap: low confidence increases priority;
   - fairness boost: subjects not studied recently get a small boost;
   - the next exam gets an extra push close to its date.

2. **`StudyScheduler`** loops day by day from the start date to the last exam:
   - skips exam days completely;
   - skips weekends when the student disables them;
   - uses different hour budgets for weekdays and weekends;
   - picks blocks one at a time using `score / (blocksAlreadyAllocated + 1)`, which is a weighted fair allocation;
   - caps each subject per day so one paper cannot consume the whole day;
   - inserts the configured break minutes between blocks;
   - stays inside the preferred start/end window;
   - creates **REVISION** blocks inside the revision window or when all chapters are complete;
   - never schedules a session after the subject's exam.

3. **`TimetableGenerator`** loads the student's MySQL data, calls the scheduler, replaces future planned sessions (completed history is preserved), saves the new plan and returns the priority explanation shown in the UI.

Regenerating a plan:
- keeps completed sessions;
- deletes future generated `PLANNED` sessions;
- marks old planned sessions as `MISSED` before rebuilding.

---

## 8. REST API

Base URL: `http://localhost:8080/api`. All routes except `/health`, `/auth/register` and `/auth/login` require `Authorization: Bearer <token>`.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/health` | Public health check |
| POST | `/auth/register` | Create account and return JWT |
| POST | `/auth/login` | Login and return JWT |
| GET | `/auth/me` | Current user |
| GET/PUT | `/users/profile` | Read/update profile |
| PUT | `/users/password` | Change password |
| GET/PUT | `/preferences` | Read/update study preferences |
| GET/POST | `/subjects` | List/create subjects |
| GET/PUT/DELETE | `/subjects/{id}` | Read/update/delete subject |
| PATCH | `/subjects/{id}/progress` | Update chapters and confidence |
| GET/POST | `/subjects/{subjectId}/chapters` | List/create chapters |
| PUT/DELETE | `/chapters/{id}` | Update/delete chapter |
| PATCH | `/chapters/{id}/toggle` | Toggle chapter completion |
| GET | `/exams`, `/exams/upcoming` | List all/upcoming exams |
| POST | `/exams` | Create exam |
| PUT/DELETE | `/exams/{id}` | Update/delete exam |
| POST | `/timetable/generate` | Generate a new plan |
| GET | `/timetable/daily?date=` | Daily plan |
| GET | `/timetable/weekly?startDate=` | Weekly plan |
| POST | `/timetable/rebalance` | Move missed work forward |
| PATCH | `/sessions/{id}/complete` | Mark session complete |
| PATCH | `/sessions/{id}/skip` | Mark session skipped |
| PUT | `/sessions/{id}/reschedule` | Move a session |
| POST | `/sessions/personal` | Add a personal study block |
| DELETE | `/sessions/{id}` | Delete a session |
| GET | `/dashboard` | Dashboard totals and charts |
| GET | `/progress` | Preparation and weekly progress |
| POST | `/progress/log` | Log study hours/chapters |
| GET | `/recommendations` | Explainable study recommendations |
| GET | `/notifications` | Notification feed and unread count |
| PATCH | `/notifications/{id}/read` | Mark one read |
| POST | `/notifications/read-all` | Mark all read |
| DELETE | `/notifications/{id}` | Delete one |
| GET | `/pdf/daily`, `/pdf/full` | Download PDF timetable |

Import `postman/ExamEase_API_Collection.json` into Postman. Run **Auth > Login** first; its test script stores the JWT in the `{{token}}` collection variable used by every other request.

---

## 9. Testing

### Automated backend tests

```cmd
cd backend
mvn test
```

Current result: **14 tests, 0 failures**, covering:

- no study block on an exam day;
- nothing scheduled after the last exam;
- daily budget and preferred time window respected;
- weekend exclusion and separate weekend budget;
- revision sessions created in the revision window;
- fair allocation across subjects;
- empty plan when no upcoming exams exist;
- priority reasons and descending priority order;
- closer exams score higher;
- importance/difficulty and preparation gaps increase priority;
- recommended daily hours stay capped;
- exam-day reasons are explicit.

### Manual module checklist

| Step | Expected result |
|---|---|
| Open `/api/health` | `{"status":"UP", ...}` |
| Register a new account | JWT returned, redirected to dashboard |
| Login with demo account | Dashboard loads with real data |
| Add subject | Subject appears with chapter checklist and preparation % |
| Add exam to subject | Countdown, venue, preparation status appear |
| Generate timetable | Sessions created, priorities displayed |
| Open daily timetable | Today's blocks, breaks, complete/skip/reschedule actions |
| Open weekly calendar | Seven-day plan with planned/completed hours |
| Open progress | Overall %, subject breakdown, weekly chart |
| Open recommendations | Rule-based advice with actions |
| Mark session complete | Dashboard and progress numbers update |
| Download daily/full PDF | Valid PDF files download |
| Log out and open `/dashboard` | Redirected to login |
| Login as another user | Cannot read the first user's subjects/exams (404) |

The project was also tested through the running React app: login, dashboard, all 12 pages, and subject creation via the UI form all worked with no console errors.

---

## 10. Important implementation notes

- **JWT is stateless.** `JwtAuthenticationFilter` validates the token on every request and loads the user; no server session is stored.
- **Ownership checks are enforced in services,** not only in controllers. For example, `SubjectService.owned(id, userId)` throws 404 if the subject belongs to someone else.
- **Validation errors return a consistent JSON body** with `timestamp`, `status`, `error` and `message`.
- **Reserved-word fix:** the `study_sessions` boolean column is named `auto_generated` because `GENERATED` is reserved in MySQL 8/9. The Java property is still `generated`.
- **Dates:** the backend uses `Asia/Kolkata`; frontend date handling uses `YYYY-MM-DD` strings to avoid timezone shifts.
- **PDFs** are generated with OpenPDF and streamed with `Content-Type: application/pdf`.

---

## 11. Troubleshooting

| Problem | Fix |
|---|---|
| `Access denied for user 'root'@'localhost'` | Set the correct `DB_PASSWORD`; the default in `application.properties` is `root` |
| `Unknown database 'examease_db'` | Run `database/schema.sql` first |
| Port 8080 already in use | Stop the other process or set `SERVER_PORT=8081` and update the Vite proxy |
| Frontend shows network errors | Confirm the backend is running on port 8080 |
| `npm install` warnings | Warnings are fine; only errors stop the build |
| CORS error | Add your frontend origin to `CORS_ORIGINS` |
| Regenerating deletes my plan | Only future generated `PLANNED` sessions are replaced; completed sessions and personal sessions are kept |
| MySQL reserved word error on `generated` | Re-run the current `schema.sql`; the column is now `auto_generated` |

---

## 12. Viva / interview explanation (short)

**Why not divide hours equally?**
Because equal hours ignore urgency, difficulty and current preparation. ExamEase scores each subject every day and allocates time proportionally, so an unprepared difficult paper close to its date gets more time, while later papers still receive fair attention.

**What makes it "intelligent"?**
The score combines exam proximity, importance, difficulty, preparation gap, confidence, and time since last study. The scheduler then uses a fairness divisor (`allocated + 1`) so the same subject does not monopolise every day, and it adds revision windows and breaks.

**How is data isolation guaranteed?**
Every service resolves the current user from the JWT and queries by `userId` or verifies ownership before returning or mutating a record. A second account receives 404 for another student's subject or exam.

**Why JWT instead of sessions?**
It keeps the API stateless, works naturally with React/Axios, and scales without server-side session storage. Passwords are still hashed with BCrypt; the JWT only carries identity and expiry.

**Why is `StudyScheduler` a separate class?**
It has no database or Spring dependencies, so it can be unit tested deterministically. The 14 automated tests exercise exam-day rules, budgets, weekends, revision windows and fairness without starting a server.

**What happens when a student misses a session?**
Old planned sessions are marked `MISSED`. The rebalance endpoint moves incomplete work to the next available days before the relevant exam, and the dashboard reflects the real completion rate.

---

## 13. Default credentials and ports

| Item | Value |
|---|---|
| Frontend | http://localhost:5173 |
| Backend | http://localhost:8080 |
| API base | http://localhost:8080/api |
| Demo email | demo@examease.com |
| Demo password | demo123 |
| Database | examease_db (MySQL, port 3306) |

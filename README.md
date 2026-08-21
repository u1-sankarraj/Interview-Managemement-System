# Interview Lifecycle & Scheduling Platform

Spring Boot 3 / Java 17 backend for managing the end-to-end interview process:
candidate intake → interview scheduling → interviewer feedback → hiring decision.

Built with multi-role RBAC (`ADMIN`, `HR`, `INTERVIEWER`, `CANDIDATE`), JWT authentication,
interviewer double-booking prevention, and async email notifications.

## Tech stack
Java 17 · Spring Boot 3.3.2 · Spring Data JPA · Spring Security 6 · PostgreSQL 16 · Flyway ·
Docker / Docker Compose · JWT (jjwt 0.12.5) · Lombok · springdoc-openapi 2.5 · Spring Boot
Actuator · JUnit 5 · Mockito · AssertJ · H2 (test scope)

## What's built

- **Domain model**: `User`, `Candidate`, `Interview`, `Feedback` entities with a Flyway-owned
  schema (`ddl-auto: validate`, not `update` — deliberate, see Architecture Notes below)
- **JWT authentication**: stateless access tokens (15 min) + refresh tokens (7 days), BCrypt
  password hashing, a custom `OncePerRequestFilter` populating Spring Security's context
- **Role-based access control** at two levels:
  - URL-level, in `SecurityConfig` (e.g. only `HR`/`ADMIN` can `POST /api/interviews`)
  - Record-level, in the service layer (an `INTERVIEWER` can only act on interviews assigned
    to them; a `CANDIDATE` can only view their own interviews)
- **Interview scheduling with double-booking prevention** — every schedule/reschedule call
  checks the interviewer's proposed time window against existing bookings via a JPQL overlap
  query and rejects conflicts with `409 Conflict`
- **Interview lifecycle state machine** — `SCHEDULED → RESCHEDULED → SCHEDULED`, `→ COMPLETED`,
  `→ CANCELLED`, `→ NO_SHOW`; terminal states reject further transitions
- **Feedback workflow** — interviewers submit a scorecard (technical/communication scores,
  verdict, comments); submitting feedback auto-completes the interview; one feedback per
  interview enforced at both DB and service level; candidates cannot read feedback
- **Async email notifications** (interview scheduled/cancelled, feedback submitted) that fail
  silently and log a warning rather than ever blocking the calling workflow
- **Swagger UI** at `/swagger-ui/index.html` with a working bearer-token Authorize button
- **41 tests**: Mockito unit tests for every service, a real-object JWT test, and a full
  Spring-context integration test proving registration → login → JWT-gated request works
  end-to-end through the actual Security filter chain
- **Docker**: multi-stage build, non-root runtime user, `HEALTHCHECK` via Spring Actuator

## Project structure
```
src/main/java/com/yuvan/interviewscheduler/
 ├── entity/        # User, Candidate, Interview, Feedback
 ├── enums/         # Role, InterviewStatus, InterviewMode, FeedbackVerdict
 ├── repository/    # Spring Data JPA repositories (incl. interviewer overlap query)
 ├── security/      # JwtService, JwtAuthenticationFilter, CustomUserDetails(Service)
 ├── config/        # SecurityConfig, OpenApiConfig
 ├── service/       # AuthService, CandidateService, InterviewService, FeedbackService, EmailService
 ├── controller/    # AuthController, CandidateController, InterviewController, FeedbackController
 ├── dto/           # auth/, candidate/, interview/, feedback/ — request/response records
 ├── exception/     # GlobalExceptionHandler + custom exceptions
 └── InterviewSchedulerApplication.java
src/main/resources/
 ├── application.yml, application-docker.yml
 └── db/migration/V1__init_schema.sql
src/test/java/com/yuvan/interviewscheduler/
 ├── service/       # AuthServiceTest, CandidateServiceTest, InterviewServiceTest, FeedbackServiceTest
 ├── security/      # JwtServiceTest
 ├── integration/   # AuthControllerIntegrationTest (full Spring context + H2)
 └── InterviewSchedulerApplicationTests.java  # context-load smoke test
```

## Running it

```bash
# Start Postgres + app together
docker-compose up --build

# Or run locally against a local Postgres instance
mvn spring-boot:run
```

Default local DB connection (override via env vars `DB_USERNAME` / `DB_PASSWORD`):
```
jdbc:postgresql://localhost:5432/interview_scheduler
```

To send real emails, set SMTP credentials (Gmail requires an App Password):
```bash
export MAIL_USERNAME=your_email@gmail.com
export MAIL_PASSWORD=your_app_password
```
Without these, the app still runs fine — emails fail silently and log a warning.

## Running the tests
```bash
mvn test
```
Tests run against H2 in-memory (`src/test/resources/application-test.yml`), so no Postgres
or Docker is needed to run the suite.

## Try it

```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Priya HR","email":"priya@company.com","password":"SecurePass123","role":"HR"}'

# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"priya@company.com","password":"SecurePass123"}'

# Use the access token from the login response
curl http://localhost:8080/api/candidates \
  -H "Authorization: Bearer <accessToken>"
```

Or open `http://localhost:8080/swagger-ui/index.html`, click **Authorize**, paste the token,
and try any endpoint interactively.

## API surface

| Method | Endpoint | Roles |
|--------|----------|-------|
| POST | `/api/auth/register` | public |
| POST | `/api/auth/login` | public |
| POST | `/api/auth/refresh` | public |
| POST | `/api/candidates` | HR, ADMIN |
| PUT | `/api/candidates/{id}` | HR, ADMIN |
| DELETE | `/api/candidates/{id}` | HR, ADMIN |
| GET | `/api/candidates/{id}`, `/api/candidates?keyword=` | HR, ADMIN, INTERVIEWER |
| POST | `/api/interviews` | HR, ADMIN |
| PUT | `/api/interviews/{id}` (reschedule) | HR, ADMIN |
| PATCH | `/api/interviews/{id}/status` | HR, ADMIN, assigned INTERVIEWER |
| DELETE | `/api/interviews/{id}` (cancel) | HR, ADMIN |
| GET | `/api/interviews/me` | INTERVIEWER, CANDIDATE (scoped to self), HR, ADMIN |
| GET | `/api/interviews/{id}` | HR, ADMIN, assigned INTERVIEWER, owning CANDIDATE |
| GET | `/api/interviews/candidate/{candidateId}` | HR, ADMIN, INTERVIEWER |
| POST | `/api/feedback/interview/{interviewId}` | assigned INTERVIEWER |
| GET | `/api/feedback/interview/{interviewId}` | HR, ADMIN, assigned INTERVIEWER |

## Architecture notes (for interview conversations)

**Why Flyway + `ddl-auto: validate` instead of `update`?** `update` silently mutates the
schema based on whatever the entities currently look like — fine solo, a liability on a team,
since two developers' entity changes can diverge with no record of what changed or why.
Flyway migrations are explicit, ordered, and reviewable in a PR.

**Why is double-booking prevention a repository query instead of an in-memory check?**
Doing the overlap check in the database (`WHERE scheduled_start < :end AND scheduled_end >
:start`) is correct under concurrent load in a way fetch-then-check-in-Java is not — two
simultaneous requests to book the same interviewer could both pass an in-memory check before
either commits. This project does not yet add a DB-level unique constraint or pessimistic
lock to fully close that race — worth naming as a known limitation if asked "how would you
make this bulletproof under concurrent load?"

**Why record-level ownership in the service layer, not just URL-level RBAC?** URL rules like
`hasRole("INTERVIEWER")` can only say "is this user's role allowed to hit this endpoint at
all" — they can't know if *this specific* interviewer owns *this specific* interview. That
check needs the loaded row, so it has to live in the service layer.

## Honest known gaps (not part of this resume project, but good to name if asked)
- No refresh token rotation or server-side revocation list — refresh tokens are valid until
  expiry with no way to invalidate them early
- No rate limiting on `/api/auth/login` (brute-force protection)
- No pagination on list endpoints (`/api/candidates`, `/api/interviews/**`)
- The double-booking check has a small theoretical race window under true concurrent writes
  (see above) — closing it fully needs a DB constraint or advisory lock, not just the query

## Bugs found and fixed while building this
Two real issues were caught and fixed during development, worth being able to speak to:
1. A stray edit briefly deleted the `rescheduleInterview` method signature while wiring in
   email notifications — caught by re-reading the file before writing tests against it.
2. `SecurityConfig` referenced `/actuator/health` from early on, but the Actuator dependency
   that serves it was never added to the POM — caught by the context-load smoke test, which
   is exactly the kind of cheap test that earns its place in a suite.

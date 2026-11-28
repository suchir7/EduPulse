## Framework versions

- Spring Boot 4.0.8
- Spring Cloud 2025.1.3
- Java 17+

The Gateway uses the Spring Cloud Gateway Server WebFlux starter and the current `spring.cloud.gateway.server.webflux.*` configuration namespace.

# EduPulse Academic Information System (PS031)

A microservices implementation of the *Student Information & Academic
Performance Management Platform* problem statement: JWT auth, dynamic
service registration via Eureka, load-balanced routing via an API Gateway,
and an `Attendance -> Student -> Result` inter-service chain.

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the full design and A
diagram, and the rubric mapping table at the bottom of that file.

## GitHub Login

The auth-service supports **Login with GitHub** using Spring Security OAuth2. GitHub is used only to authenticate the user; after a successful login, EduPulse creates/updates a local user and issues its normal EduPulse JWT.

1. Create a GitHub OAuth App in GitHub Developer Settings.
2. Set the Authorization callback URL to exactly `http://localhost:8080/login/oauth2/code/github`. GitHub requires the callback URL used by the authorization flow to match a configured callback URL.
3. Start the platform.
4. Set the variables in `.env` (copy `.env.example`), then start the platform with Docker Compose.
5. Open `http://localhost:8080/oauth2/authorization/github`.
6. After GitHub authorization, the auth service returns the EduPulse JWT as JSON. Use that JWT as `Authorization: Bearer <token>` for Student/Attendance/Result APIs.

Set these environment variables before starting Docker: `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET`, and optionally `GITHUB_REDIRECT_URI`. The default redirect URL is `http://localhost:8080/login/oauth2/code/github`; override it with `GITHUB_REDIRECT_URI` if your deployment uses another public URL.

New GitHub users receive the `STUDENT` role by default. Do not grant `ADMIN` from OAuth profile data.

## Modules

| Module | Port | Responsibility |
|---|---|---|
| `eureka-server` | 8761 | Service registry |
| `api-gateway` | 8080 | Single entry point, routing, JWT validation, load balancing |
| `auth-service` | 8081 | Register/login, issues JWTs |
| `student-service` | 8082 | Student profile CRUD (source of truth) |
| `attendance-service` | 8083 | Attendance logging, validates student via Feign |
| `result-service` | 8084 | Marks/grades, validates student + attendance eligibility via Feign |
| `common-security` | - | Shared `JwtUtil` (used by `auth-service` and `api-gateway` only) |

## Prerequisites

- JDK 17
- Maven 3.9+
- (Optional) Docker + Docker Compose

> **Verification note:** the source/configuration was statically checked and the
> IDE-level code warnings were cleaned up. A full Spring Boot runtime build could
> not be executed in the verification environment because Maven/Docker and
> external Maven dependency downloads were unavailable. Run `mvn clean test`
> on your machine before the demo, then run `scripts/smoke-test.ps1` after the
> services are up. See [`docs/TEST-REPORT.md`](docs/TEST-REPORT.md).

## Build

```bash
mvn clean install
```

This builds `common-security` first (it's a dependency of `auth-service`
and `api-gateway`), then all six modules, and runs the included unit/
integration tests (`mvn test` for tests only).

## Run (local, no Docker)

Start each module in its own terminal, **in this order** (each one registers
itself with Eureka on boot, and the gateway/services need Eureka up first):

```bash
# 1
cd eureka-server && mvn spring-boot:run

# 2 (wait ~10s for eureka-server to be up)
cd auth-service && mvn spring-boot:run
cd student-service && mvn spring-boot:run
cd attendance-service && mvn spring-boot:run
cd result-service && mvn spring-boot:run

# 3 (once the above are registered - check http://localhost:8761)
cd api-gateway && mvn spring-boot:run
```

Check registrations at the Eureka dashboard: http://localhost:8761

## Run with Docker Compose

```bash
docker compose up --build
```

## Try it end to end (curl)

```bash
# 1. Register a faculty member and an admin already exists (admin / Admin@123, seeded on auth-service boot)
curl -X POST http://localhost:8080/auth/register -H "Content-Type: application/json" -d '{
  "username": "faculty1", "password": "Faculty@123",
  "fullName": "Dr. Rao", "email": "rao@edupulse.local", "role": "FACULTY"
}'

# 2. Login to get a JWT
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" -d '{
  "username": "faculty1", "password": "Faculty@123"
}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")

# 3. Create a student
curl -X POST http://localhost:8080/students -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{
  "rollNumber": "2024CSE001", "fullName": "Asha Rao", "email": "asha@example.com",
  "department": "CSE", "semester": 5, "academicYear": "2026-2027", "batch": "2024-2028"
}'
# -> note the returned "id", use it below as {studentId}

# 4. Mark attendance (repeat with different dates to build up a percentage)
curl -X POST http://localhost:8080/attendance -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{
  "studentId": 1, "subjectCode": "CS301", "subjectName": "SOA",
  "date": "2026-09-01", "status": "PRESENT"
}'

# 5. Check attendance percentage
curl http://localhost:8080/attendance/student/1/subject/CS301/percentage -H "Authorization: Bearer $TOKEN"

# 6. Publish a result (rejected with 409 if attendance < 75%)
curl -X POST http://localhost:8080/results -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{
  "studentId": 1, "subjectCode": "CS301", "subjectName": "SOA",
  "semester": 5, "marksObtained": 85, "maxMarks": 100
}'

# 7. Transcript / GPA
curl http://localhost:8080/results/student/1/transcript -H "Authorization: Bearer $TOKEN"
```

Try calling any of the above without the `Authorization` header, or with
`student1`/`STUDENT` role instead of `faculty1`, to see the JWT and
role-based access control (`@PreAuthorize`) in action.

## Testing

```bash
mvn test
```

Covers:
- `JwtUtilTest` — token generation, validation, tampering, expiry
- `AuthControllerIntegrationTest` — register/login flow end to end
- `StudentControllerIntegrationTest` — role-based access, missing-auth rejection
- `AttendanceServiceTest` — attendance percentage calculation
- `GradeCalculatorTest` / `ResultServiceTest` — grading + the attendance-eligibility rule

## Demonstrating load balancing (task: "Enable Load Balancing")

Run a second instance of `student-service` on a different port:

```bash
cd student-service && mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8092
```

Both instances register under the same Eureka app name (`STUDENT-SERVICE`).
Requests routed through the gateway (`lb://STUDENT-SERVICE`) and Feign calls
from `attendance-service`/`result-service` will now be load-balanced across
both instances automatically — no config change needed.

## Rubric coverage

See the table in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md). The two
items in your rubric sheets that aren't code deliverables — the **LinkedIn
article** and **MOOC certificate progress** — are yours to do personally;
see `docs/linkedin-article-draft.md` for a starting draft you can edit and
publish under your own name.

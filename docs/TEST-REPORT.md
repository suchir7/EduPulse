# EduPulse Verification Report

## Verification performed on the delivered ZIP

### Static checks

- All 7 Maven modules and their source trees were inspected.
- All `application.yml` files and `docker-compose.yml` parse successfully as YAML.
- Java source brace balance was checked across the project.
- Duplicate Java imports were checked.
- The warnings visible in the IDE screenshot were addressed:
  - removed unused `ActiveProfiles` import;
  - removed unnecessary `@SuppressWarnings("unchecked")` from `JwtUtil`;
  - added `serialVersionUID` to custom runtime exceptions.
- Gateway load-balancing dependency is now declared explicitly with `spring-cloud-starter-loadbalancer`.
- Duplicate database records now return HTTP 409 instead of leaking as an unhandled database exception.
- Result validation now rejects negative marks/invalid semester values and prevents `marksObtained > maxMarks`.
- Gateway CORS preflight (`OPTIONS`) requests are allowed through the JWT filter.

### Runtime limitation

A full Maven/Spring Boot runtime test could not be executed in this verification environment because Maven is not installed and external Maven dependency downloads are unavailable. Docker is also not available here. Therefore, this report does **not** claim that the six running processes were successfully started in this environment.

The project already contains unit/integration tests. On a machine with JDK 17 and Maven 3.9+, run:

```bash
mvn clean test
```

Then start the platform with:

```bash
docker compose up --build
```

or run the services individually as described in `README.md`.

## End-to-end smoke test

After the services are running, from PowerShell run:

```powershell
.\scripts\smoke-test.ps1
```

The script checks:

1. Eureka dashboard availability.
2. Faculty registration and JWT login.
3. Gateway rejection without a JWT.
4. Student creation and retrieval.
5. Attendance creation and 75% calculation.
6. Duplicate attendance rejection.
7. Result publication at the 75% threshold.
8. Transcript retrieval.
9. Below-75% result rejection.
10. Admin login and attendance override.
11. Student-role authorization failure when creating a student.

## Rubric mapping

| Rubric | Verification / implementation |
|---|---|
| Problem Analysis & Requirement Specification | `README.md`, `docs/ARCHITECTURE.md` |
| Microservice Identification & Service Discovery | Eureka + Auth, Student, Attendance, Result services |
| JWT Authentication | `common-security/JwtUtil`, Auth service token issuance, Gateway validation |
| API Gateway Configuration | Gateway routes, `lb://` routing, explicit LoadBalancer dependency, CORS |
| Inter-service communication | Feign Student/Attendance clients and forwarded identity headers |
| Testing / Deployment | Maven tests, Docker Compose, `scripts/smoke-test.ps1` |
| LinkedIn / DTI article | `docs/linkedin-article-draft.md`; publish/review manually |

## IDE lifecycle warnings

The project was upgraded from Spring Boot 3.2.5 / Spring Cloud 2023.0.1 to Spring Boot 4.0.8 / Spring Cloud 2025.1.3. Gateway configuration was migrated to the current Server WebFlux property namespace. This removes the old Spring Boot 3.2 lifecycle warnings rather than suppressing them.

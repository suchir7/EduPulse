# EduPulse Backend Verification

## Architecture verified statically

- `eureka-server` is the only Eureka server and runs on `8761`.
- `auth-service`, `student-service`, `attendance-service`, `result-service`, and `api-gateway` are Eureka clients.
- Gateway routes use Eureka + Spring Cloud LoadBalancer (`lb://...`).
- `attendance-service` calls `STUDENT-SERVICE` through OpenFeign.
- `result-service` calls `STUDENT-SERVICE` and `ATTENDANCE-SERVICE` through OpenFeign.
- Docker Compose overrides Eureka's URL to `http://eureka-server:8761/eureka/`.
- Local IDE runs use the default `http://localhost:8761/eureka/`.
- Gateway is the only business HTTP service exposed to the host in Docker; internal services use `expose`.

## Eureka registrations expected

After startup, the Eureka dashboard/registry should contain:

- API-GATEWAY
- AUTH-SERVICE
- STUDENT-SERVICE
- ATTENDANCE-SERVICE
- RESULT-SERVICE

The Eureka server itself does not register with itself.

## Runtime test

From the extracted project root on Windows:

```powershell
docker compose up --build
```

Then, in a second terminal:

```powershell
.\scripts\smoke-test.ps1
```

The smoke test now verifies the actual Eureka registry before exercising the API flow. It checks JWT login, Gateway authorization, Student creation/retrieval, Attendance -> Student Feign communication, duplicate attendance handling, Result -> Attendance/Student communication, attendance eligibility, admin override, and role authorization.

## Environment note

This verification environment does not have Maven or Docker installed, so the final runtime build/startup must be executed on the developer machine or CI. The source/configuration checks in this report are static checks; they are not a substitute for the runtime test.

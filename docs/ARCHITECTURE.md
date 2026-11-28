# Architecture — EduPulse Academic Information System (PS031)

## Problem statement recap
EduPulse Academy needs an institutional platform to centralize student
profiles, automate attendance logging, and evaluate transcript/grading
records, built as decoupled microservices with JWT security, dynamic
service registration (Eureka), and load-balanced routing (API Gateway).

## Service map

```mermaid
flowchart LR
    Client[Faculty / Student / Admin client]

    Client -->|1. login| GW
    Client -->|2. Bearer JWT on every call| GW

    subgraph Registry
        EU[Eureka Server :8761]
    end

    GW["API Gateway :8080\n- routes by path\n- validates JWT once\n- forwards X-Auth-User/Roles"]

    AUTH["auth-service :8081\n- GitHub OAuth2 login + optional local register/login\n- issues JWT"]
    STU["student-service :8082\n- student profiles (source of truth)"]
    ATT["attendance-service :8083\n- attendance records"]
    RES["result-service :8084\n- marks/grades"]

    GW -->|lb://AUTH-SERVICE| AUTH
    GW -->|lb://STUDENT-SERVICE| STU
    GW -->|lb://ATTENDANCE-SERVICE| ATT
    GW -->|lb://RESULT-SERVICE| RES

    ATT -->|Feign: validate student exists| STU
    RES -->|Feign: validate student exists| STU
    RES -->|Feign: check attendance %| ATT

    AUTH -.registers.-> EU
    STU -.registers.-> EU
    ATT -.registers.-> EU
    RES -.registers.-> EU
    GW -.discovers via.-> EU
```

## Why this shape

- **Student Service is the source of truth.** Both Attendance and Result
  call it (`GET /students/{id}`) before writing anything, so an attendance
  record or a grade can never reference a student that doesn't exist. This
  is the `Attendance -> Student` link from the problem statement.
- **Result Service completes the chain** by calling Attendance Service for
  the attendance percentage before publishing a grade, enforcing a 75%
  eligibility rule (`Attendance -> Student -> Result`).
- **JWT is validated exactly once, at the Gateway.** Downstream services
  trust the `X-Auth-User` / `X-Auth-Roles` headers the gateway sets, instead
  of every service re-implementing token parsing. This is a standard
  "edge authentication" pattern for SOA/microservices. When one service
  calls another directly (Feign), it forwards those same headers so the
  callee's security still applies.
- **Eureka + Spring Cloud LoadBalancer give load balancing for free.** Every
  `lb://SERVICE-NAME` URI (in the Gateway routes and in the Feign clients)
  is resolved against whatever instances are currently registered. Run two
  copies of `student-service` on different ports and both the Gateway and
  Feign will round-robin between them with no code change.
- **Each service owns its own database** (H2 for the assignment; swap the
  datasource URL for Postgres/MySQL in production) — a core SOA/microservices
  principle: services don't share tables.

## Attendance eligibility rule (Result Service)

```
percentage = (marksObtained / maxMarks) * 100
grade      = O(90+) / A+(80+) / A(70+) / B+(60+) / B(50+) / C(40+) / F

if attendance% < 75:
    reject with 409, unless caller is ADMIN and uses POST /results/force
```

## Rubric-to-code mapping

| Rubric row | Where it's satisfied |
|---|---|
| Problem Analysis & Requirement Specification | This document + README |
| Microservice Identification & Service Discovery | 4 business services + `eureka-server`, each self-registering |
| JWT Authentication | `common-security/JwtUtil`, `auth-service` (issues), `api-gateway/AuthGlobalFilter` (validates) |
| API Gateway Configuration | `api-gateway/application.yml` routes, `lb://` load balancing, CORS, edge auth filter |
| Inter-service communication (Attendance→Student→Result) | `attendance-service/client/StudentClient`, `result-service/client/{StudentClient,AttendanceClient}` |

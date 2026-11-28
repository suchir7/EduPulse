# Multi-stage build - run from the repo root:
#   docker build -f attendance-service/Dockerfile -t edupulse/attendance-service .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY common-security/pom.xml common-security/pom.xml
COPY eureka-server/pom.xml eureka-server/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY student-service/pom.xml student-service/pom.xml
COPY attendance-service/pom.xml attendance-service/pom.xml
COPY result-service/pom.xml result-service/pom.xml
COPY common-security/src common-security/src
COPY attendance-service/src attendance-service/src
RUN mvn -q -pl common-security,attendance-service -am install -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/attendance-service/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]

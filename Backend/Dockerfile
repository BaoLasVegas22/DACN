FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system jobconnect && useradd --system --gid jobconnect jobconnect
COPY --from=build /workspace/target/jobconnect-api-0.1.0.jar app.jar
USER jobconnect
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

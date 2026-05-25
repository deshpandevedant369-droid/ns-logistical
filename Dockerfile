FROM gradle:7.6.4-jdk17 AS build
WORKDIR /workspace

COPY build.gradle.kts settings.gradle.kts gradle.properties ./
COPY src ./src

RUN gradle --no-daemon bootJar

FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /workspace/build/libs/relational-fleet-logistics-0.1.0.jar /app/app.jar

ENV SPRING_PROFILES_ACTIVE=cloud
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

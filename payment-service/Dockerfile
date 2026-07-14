FROM gradle:9.1.0-jdk17 AS build
WORKDIR /app

COPY settings.gradle build.gradle ./
COPY common-events/ common-events/
COPY payment-service/ payment-service/

RUN gradle :payment-service:bootJar -x test --no-daemon

FROM eclipse-temurin:17-jdk-jammy
WORKDIR /app

COPY --from=build /app/payment-service/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

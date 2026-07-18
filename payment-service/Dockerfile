FROM gradle:9.1.0-jdk17 AS build
WORKDIR /app

COPY common-events/ common-events/
COPY payment-service/ payment-service/

WORKDIR /app/payment-service
RUN gradle bootJar -x test --no-daemon

FROM eclipse-temurin:17-jdk-jammy
WORKDIR /app

COPY --from=build /app/payment-service/build/libs/*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
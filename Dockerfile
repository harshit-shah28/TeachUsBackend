# Multi-stage build for TeachUsBackend on Railway (Java 21 + Spring Boot)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S teachus && adduser -S teachus -G teachus \
    && mkdir -p /data/teachus/storage \
    && chown -R teachus:teachus /app /data/teachus

COPY --from=build /workspace/target/teachus-backend-*.jar app.jar
RUN chown teachus:teachus /app/app.jar

USER teachus

ENV SPRING_PROFILES_ACTIVE=prod
ENV TEACHUS_STORAGE_DIR=/data/teachus/storage
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]

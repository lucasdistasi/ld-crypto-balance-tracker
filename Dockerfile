FROM gradle:9.9.4-jdk25 AS builder

WORKDIR /app

COPY build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle
COPY gradlew ./
COPY src ./src

RUN chmod +x ./gradlew
RUN ./gradlew build --no-daemon

FROM eclipse-temurin:25.0.5.1_2-jre

RUN apt-get update && \
    apt-get install -y --no-install-recommends curl && \
    rm -rf /var/lib/apt/lists/* && \
    useradd -r -u 1001 cryptobt

WORKDIR /app

COPY --from=builder /app/build/libs/app.jar app.jar

USER cryptobt

EXPOSE 8089

ENTRYPOINT ["java", "-jar", "app.jar"]

# ---------- stage 1: build the jar ----------
FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /build

COPY pom.xml .

RUN mvn -B -q dependency:go-offline

COPY src ./src

RUN mvn -B -q package -DskipTests

# ---------- stage 2: a small image that only runs it ----------
FROM eclipse-temurin:25-jre

RUN useradd --system --create-home appuser

WORKDIR /app

COPY --from=build /build/target/*.jar app.jar

USER appuser

EXPOSE 8080

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k"

ENTRYPOINT ["java", "-jar", "app.jar"]

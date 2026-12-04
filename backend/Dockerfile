# Backend image for Render (or any Docker host). Build context: backend/
# ---- build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# tests need an embedded PostgreSQL; they run in CI / locally, not in the image build
RUN mvn -B -q package -DskipTests

# ---- run ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/*.jar app.jar
USER app
# Render's free plan has 512 MB: cap the heap, small thread stacks, quicker startup
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
# Render sets PORT; application.properties reads it (default 8080)
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

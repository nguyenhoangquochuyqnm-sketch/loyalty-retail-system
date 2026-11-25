# Stage 1: Build the Spring Boot application (backend + frontend)
FROM eclipse-temurin:21-jdk-noble AS builder

WORKDIR /workspace

ARG MAVEN_PROFILES=prod

# Copy Maven wrapper and descriptors first for better layer caching
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -ntp -B dependency:go-offline

# Copy project sources and build executable JAR
COPY . .
RUN ./mvnw -ntp -B package -P${MAVEN_PROFILES} -DskipTests \
    && find target -maxdepth 1 -name '*.jar' ! -name '*.original' -exec cp {} /workspace/app.jar \;

# Stage 2: Minimal runtime image
FROM eclipse-temurin:21-jre-noble

WORKDIR /app

ENV SPRING_OUTPUT_ANSI_ENABLED=ALWAYS

COPY --from=builder --chown=1000:1000 /workspace/app.jar /app/app.jar

EXPOSE 8080

USER 1000

ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS} -XX:+AlwaysPreTouch -jar /app/app.jar \"$@\"", "--"]

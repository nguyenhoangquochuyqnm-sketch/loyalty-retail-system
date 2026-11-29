# Stage 1: Build the Spring Boot application (backend + frontend) and extract layers
FROM eclipse-temurin:21-jdk-noble AS builder

WORKDIR /workspace

ARG MAVEN_PROFILES=prod

# Copy Maven wrapper and build descriptors first for better layer caching
COPY mvnw pom.xml sonar-project.properties checkstyle.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -ntp -B dependency:go-offline -P${MAVEN_PROFILES}

# Copy project sources and build executable JAR, then extract Spring Boot layers
COPY . .
RUN ./mvnw -ntp -B package -P${MAVEN_PROFILES} -DskipTests -Dspotless.apply.skip=true \
    && find target -maxdepth 1 -name '*.jar' ! -name '*.original' -exec cp {} /workspace/app.jar \; \
    && java -Djarmode=tools -jar /workspace/app.jar extract --layers --destination /workspace/extracted \
    && mkdir -p /workspace/extracted/dependencies /workspace/extracted/spring-boot-loader /workspace/extracted/snapshot-dependencies /workspace/extracted/application

# Stage 2: Minimal runtime image using extracted Spring Boot layers
FROM eclipse-temurin:21-jre-noble

WORKDIR /app

ENV SPRING_OUTPUT_ANSI_ENABLED=ALWAYS \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom"

COPY --from=builder --chown=1000:1000 /workspace/extracted/dependencies/ ./
COPY --from=builder --chown=1000:1000 /workspace/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=1000:1000 /workspace/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=1000:1000 /workspace/extracted/application/ ./

EXPOSE 8080

USER 1000

ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS} -jar /app/app.jar \"$@\"", "--"]

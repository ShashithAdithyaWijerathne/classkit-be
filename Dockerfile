FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN groupadd --system appgroup && useradd --system --gid appgroup appuser
RUN mkdir -p /app/config /app/storage/uploads && chown -R appuser:appgroup /app
COPY --from=build /build/target/classkit-*.jar /app/app.jar
USER appuser
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "/app/app.jar", "--spring.config.additional-location=optional:file:/app/config/application.properties"]

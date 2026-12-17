# ---------- build stage ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp package -DskipTests

# ---------- runtime stage ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S digitalhub && adduser -S digitalhub -G digitalhub \
    && mkdir -p /var/lib/digitalhub/storage && chown -R digitalhub:digitalhub /var/lib/digitalhub
COPY --from=build /app/target/digitalhub-backend.jar app.jar
USER digitalhub
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

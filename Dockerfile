# 1. Build the React frontend
FROM node:22-alpine AS frontend
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build -- --outDir dist

# 2. Build the Spring Boot app with the frontend inside it
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app
COPY backend/pom.xml ./
RUN mvn -q dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /app/dist ./src/main/resources/static
RUN mvn -q package -DskipTests \
    && java -Djarmode=tools -jar target/balikuep.jar extract --destination extracted

# 3. Run it
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend /app/extracted/ ./

# Sized for Render's free plan: 512 MB of memory and a small share of a CPU
ENV JAVA_OPTS="-XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:MaxRAMPercentage=45 -Xss512k"

# Start once without a database and save the loaded classes (a CDS archive).
# This makes the app wake up faster. The values here are only for this step.
RUN DB_URL=jdbc:mysql://localhost/none DB_USERNAME=none DB_PASSWORD=none \
    JWT_SECRET=only-used-while-building-the-image \
    java $JAVA_OPTS -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh \
      -Dspring.sql.init.mode=never \
      -Dspring.jpa.hibernate.ddl-auto=none \
      -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
      -Dspring.jpa.database-platform=org.hibernate.dialect.MySQLDialect \
      -jar balikuep.jar

RUN useradd --system balikuep
USER balikuep

EXPOSE 8080
CMD ["sh", "-c", "exec java $JAVA_OPTS -XX:SharedArchiveFile=app.jsa -jar balikuep.jar"]

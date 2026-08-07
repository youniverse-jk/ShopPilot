FROM maven:3.9.12-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY backend/pom.xml backend/pom.xml
RUN mvn -B -pl backend -am dependency:go-offline
COPY backend backend
COPY database database
RUN mvn -B -pl backend -am package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 10001 shoppilot
COPY --from=build /workspace/backend/target/shoppilot-backend-*.jar app.jar
USER shoppilot
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]


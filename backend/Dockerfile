FROM maven:3.9.12-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN groupadd --system fairqueue && useradd --system --gid fairqueue fairqueue
COPY --from=build /workspace/target/fairqueue-api-0.1.0-SNAPSHOT.jar /app/fairqueue.jar
USER fairqueue
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/fairqueue.jar"]

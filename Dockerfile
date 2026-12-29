FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/event-planner-1.0.0-SNAPSHOT.jar /app/event-planner.jar
ENV SPRING_PROFILES_ACTIVE=prod
ENV APP_BASE_URL=https://java-project.rimbra.live
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java -Xms64m -Xmx256m -XX:+UseSerialGC -Dserver.port=${PORT:-8080} -jar /app/event-planner.jar"]

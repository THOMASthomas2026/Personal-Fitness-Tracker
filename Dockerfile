FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY css ./css
COPY spring-app/pom.xml ./spring-app/pom.xml
COPY spring-app/src ./spring-app/src
WORKDIR /workspace/spring-app
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /workspace/spring-app/target/stride-fitness-web-1.0.0.jar /app/app.jar
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java -Dserver.port=${PORT:-8080} -jar /app/app.jar"]

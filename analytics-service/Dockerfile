FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 cachewise
COPY --from=build /workspace/target/*.jar /app/service.jar
USER 10001
EXPOSE 8082
ENTRYPOINT ["java","-jar","/app/service.jar"]
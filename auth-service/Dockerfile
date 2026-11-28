FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/
COPY auth-service/pom.xml auth-service/
COPY bin-monitoring-service/pom.xml bin-monitoring-service/
COPY collection-service/pom.xml collection-service/
COPY route-optimization-service/pom.xml route-optimization-service/
COPY api-gateway/pom.xml api-gateway/

COPY auth-service/src auth-service/src
RUN mvn -B -pl auth-service package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /workspace/auth-service/target/auth-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]

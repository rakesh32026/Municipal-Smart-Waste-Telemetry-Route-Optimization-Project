FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/
COPY auth-service/pom.xml auth-service/
COPY bin-monitoring-service/pom.xml bin-monitoring-service/
COPY collection-service/pom.xml collection-service/
COPY route-optimization-service/pom.xml route-optimization-service/
COPY api-gateway/pom.xml api-gateway/

COPY collection-service/src collection-service/src
RUN mvn -B -pl collection-service package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /workspace/collection-service/target/collection-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]

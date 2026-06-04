# Multi-stage build — context must be the repository root
# docker-compose sets context: . and dockerfile: menu-service/Dockerfile

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY common-lib ./common-lib
COPY menu-service ./menu-service
# Stub POMs for sibling modules so parent POM resolves without their sources
COPY ordering-service/pom.xml ./ordering-service/pom.xml
COPY kitchen-service/pom.xml  ./kitchen-service/pom.xml
COPY waiter-service/pom.xml   ./waiter-service/pom.xml
RUN mvn -pl common-lib,menu-service -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/menu-service/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]


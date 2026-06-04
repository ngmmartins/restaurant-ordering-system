FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY common-lib ./common-lib
COPY kitchen-service ./kitchen-service
COPY menu-service/pom.xml     ./menu-service/pom.xml
COPY ordering-service/pom.xml ./ordering-service/pom.xml
COPY waiter-service/pom.xml   ./waiter-service/pom.xml
RUN mvn -pl common-lib,kitchen-service -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/kitchen-service/target/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]


FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY common-lib ./common-lib
COPY ordering-service ./ordering-service
COPY menu-service/pom.xml     ./menu-service/pom.xml
COPY kitchen-service/pom.xml  ./kitchen-service/pom.xml
COPY waiter-service/pom.xml   ./waiter-service/pom.xml
RUN mvn -pl common-lib,ordering-service -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/ordering-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]


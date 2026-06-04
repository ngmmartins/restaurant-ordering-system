FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY common-lib ./common-lib
COPY waiter-service ./waiter-service
COPY menu-service/pom.xml     ./menu-service/pom.xml
COPY ordering-service/pom.xml ./ordering-service/pom.xml
COPY kitchen-service/pom.xml  ./kitchen-service/pom.xml
RUN mvn -pl common-lib,waiter-service -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/waiter-service/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]


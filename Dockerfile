FROM maven:3.9-amazoncorretto-21-alpine AS build

WORKDIR /app

COPY . .

RUN mvn clean package -DskipTests

FROM amazoncorretto:21-alpine

LABEL maintainer="flm@zenobe.com"

RUN apk add --no-cache curl

VOLUME /tmp

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

ENV TZ=Europe/London
ENV SPRING_PROFILES_ACTIVE=local

EXPOSE 8080

HEALTHCHECK --interval=30s --start-period=30s --retries=3 CMD curl --fail http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]

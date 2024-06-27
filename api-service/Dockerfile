FROM openjdk:8-jdk-alpine

RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

ARG JAR_FILE=build/libs/*.jar
COPY ${JAR_FILE} /home/spring/app.jar
ARG CLOUD_CONFIG_FILE=build/resources/main/application-cloud.yml
COPY ${CLOUD_CONFIG_FILE} /home/spring/application-cloud.yml

WORKDIR /home/spring
ENTRYPOINT ["java","-jar","/home/spring/app.jar -Dspring.profiles.active=cloud -Dspring.config.location=/home/spring/application-cloud.yml"]
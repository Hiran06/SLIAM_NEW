# FROM openjdk:17-jdk-alpine
FROM azul/zulu-openjdk-alpine:17.0.17-jdk

RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

ARG JAR_FILE=build/libs/*.jar
COPY ${JAR_FILE} /home/spring/app.jar

WORKDIR /home/spring
ENTRYPOINT ["java", "--add-opens", "java.base/java.io=ALL-UNNAMED", "-Xms1G", "-Xmx4G", "-XX:+UseParallelGC", "-jar", "/home/spring/app.jar"]


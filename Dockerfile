FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src/main src/main
RUN mvn -B compile dependency:copy-dependencies -DincludeScope=runtime

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/classes ./classes
COPY --from=build /app/target/dependency ./lib
USER 10001:10001
ENV PORT=8080 SECURE_COOKIES=true
EXPOSE 8080
CMD ["java","-XX:MaxRAMPercentage=55.0","-cp","classes:lib/*","com.devjavastore.App"]

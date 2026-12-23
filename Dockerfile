FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src/App.java src/App.java
RUN javac -encoding UTF-8 -d bin src/App.java

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/bin ./bin
USER app
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-XX:MaxRAMPercentage=60.0", "-cp", "bin", "App"]

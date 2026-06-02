# Stage 1: build
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# 의존성 레이어 분리 — pom.xml 변경 없을 때 캐시 hit
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# 소스 복사 후 패키징
COPY src src
RUN ./mvnw -B -q -Dmaven.test.skip=true package

# Stage 2: runtime
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd -r -m -U spring && chown spring:spring /app
USER spring
COPY --from=build /app/target/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

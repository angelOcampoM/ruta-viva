# Dockerfile de ayuda del Notion de la materia:
# "(NUEVO) Maven y JRE para un backend en Spring Boot, JDK 26 y Java 25"

# =========================
# Etapa 1: Build
# =========================
FROM maven:3.9-eclipse-temurin-26 AS build

WORKDIR /app

COPY pom.xml .

RUN mvn dependency:go-offline -B

COPY src ./src

RUN mvn clean package -DskipTests


# =========================
# Etapa 2: Runtime
# =========================
FROM eclipse-temurin:25-jre-jammy

# Hora de Cuernavaca para los reportes y el tiempo estimado
ENV TZ=America/Mexico_City

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]

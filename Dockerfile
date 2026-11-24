# ETAPA 1: Compilación del proyecto
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Descargar dependencias
COPY pom.xml .

RUN mvn dependency:go-offline -B

# Copiar código fuente
COPY src ./src

# Compilar y generar el archivo JAR
RUN mvn clean package -DskipTests -B


# ETAPA 2: Ejecución de la aplicación
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copiar el JAR generado
COPY --from=build /app/target/bergen-backend-0.0.1-SNAPSHOT.jar app.jar

# Puerto predeterminado
EXPOSE 8081

# Ejecutar Spring Boot
ENTRYPOINT ["java", "-jar", "app.jar"]
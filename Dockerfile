# Etapa 1: compilar
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw dependency:go-offline -B
COPY src src
RUN ./mvnw package -DskipTests -B

# Etapa 2: ejecutar
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN groupadd --system spring && useradd --system --gid spring spring
COPY --from=build /app/target/courtbook-0.0.1-SNAPSHOT.jar app.jar
USER spring
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]

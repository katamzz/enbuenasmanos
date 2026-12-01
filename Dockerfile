# Imagen para publicar En Buenas Manos en la nube (Render).
# 1) Compila el proyecto con Maven  2) Lo ejecuta con Java 21 liviano
FROM maven:3.9-eclipse-temurin-21 AS compilar
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=compilar /app/target/*.jar app.jar
# El plan gratis tiene 512 MB de memoria
ENV JAVA_TOOL_OPTIONS="-Xmx320m -XX:MaxMetaspaceSize=128m -XX:+UseSerialGC"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

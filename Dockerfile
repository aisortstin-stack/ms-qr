# Etapa 1: compila el JAR con Maven y Java 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# Etapa 2: solo el JRE y el JAR (imagen mas ligera)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/ms-qr-*.jar app.jar
EXPOSE 8088
ENV TZ=America/Mexico_City
# Arranque mas rapido: solo el compilador JIT basico (menos CPU al iniciar en el plan gratis)
ENV JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1"
# Render pone el puerto en PORT; application.yml lo lee con server.port=${PORT:8088}
ENTRYPOINT ["java", "-jar", "app.jar"]

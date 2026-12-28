# Étape 1 : Compilation du JAR avec Java 21
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src src
RUN ./mvnw -B -DskipTests package

# Étape 2 : Image d'exécution légère (JRE uniquement, optimisée pour 512 Mo de RAM)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/target/e-wallet-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=demo
ENV JAVA_OPTS="-XX:+UseSerialGC -Xms128m -Xmx320m -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar --server.port=${PORT:-8080}"]

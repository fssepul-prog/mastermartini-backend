# Imagen de un microservicio: solo el JRE y el .jar ya compilado con "./mvnw package".
# El mismo archivo sirve para los 4: docker-compose indica cuál con el argumento SERVICIO.
FROM eclipse-temurin:21-jre
WORKDIR /app
ARG SERVICIO
COPY ${SERVICIO}/target/${SERVICIO}-0.0.1-SNAPSHOT.jar app.jar
# Java usa como máximo el 70 % de la memoria que docker-compose le asigna al contenedor.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
ENTRYPOINT ["java", "-jar", "app.jar"]

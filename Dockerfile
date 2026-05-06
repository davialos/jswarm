FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

COPY target/swarm-research-1.0.0.jar app.jar

ENV NEO4J_URI=neo4j://neo4j:7687
ENV NEO4J_USERNAME=neo4j
ENV NEO4J_PASSWORD=password
ENV OPENAI_API_KEY=
ENV SERVER_PORT=8080

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]

# Deployment Guide: Swarm-of-Swarms Research Engine

## Prerequisites

- Java 21+ (or Docker)
- Neo4j 5.x
- OpenAI API key
- 2GB RAM minimum
- Maven 3.9+ (for local builds)

---

## Local Development

### Setup

1. **Clone repository**:
   ```bash
   git clone https://github.com/your-org/swarm-research.git
   cd swarm-research
   ```

2. **Configure environment**:
   ```bash
   cat > .env << EOF
   NEO4J_URI=neo4j://localhost:7687
   NEO4J_USERNAME=neo4j
   NEO4J_PASSWORD=password
   OPENAI_API_KEY=your_openai_key_here
   EOF
   ```

3. **Start Neo4j**:
   ```bash
   docker run -d \
     --name swarm-neo4j \
     -p 7687:7687 \
     -p 7474:7474 \
     -e NEO4J_AUTH=neo4j/password \
     neo4j:5.24
   ```

4. **Build and run**:
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

5. **Access dashboard**:
   ```
   http://localhost:8080
   ```

6. **View Neo4j console**:
   ```
   http://localhost:7474
   ```

---

## Production Deployment

### Docker Compose (Recommended)

1. **Build the application**:
   ```bash
   mvn clean package -DskipTests
   ```

2. **Build Docker image**:
   ```bash
   docker-compose build
   ```

3. **Start services**:
   ```bash
   OPENAI_API_KEY=your_key docker-compose up -d
   ```

4. **Verify health**:
   ```bash
   curl http://localhost:8080/api/actuator/health
   ```

5. **View logs**:
   ```bash
   docker-compose logs -f swarm-research
   ```

6. **Stop services**:
   ```bash
   docker-compose down
   ```

### Manual JAR Execution

```bash
# Build fat JAR
mvn clean package -DskipTests

# Run JAR
java -jar target/swarm-research-1.0.0.jar \
  --server.port=8080 \
  --neo4j.uri=neo4j://localhost:7687 \
  --neo4j.username=neo4j \
  --neo4j.password=password \
  --llm.openai.api-key=your_key
```

### Kubernetes (Optional)

For Kubernetes deployment, create manifests in `k8s/` directory with:
- Deployment for swarm-research
- Service for external access
- ConfigMap for non-secret configuration
- Secret for API keys and credentials
- PersistentVolumeClaim for Neo4j data

---

## Configuration

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `NEO4J_URI` | neo4j://localhost:7687 | Neo4j connection URI |
| `NEO4J_USERNAME` | neo4j | Neo4j username |
| `NEO4J_PASSWORD` | password | Neo4j password |
| `OPENAI_API_KEY` | (empty) | OpenAI API key (required) |
| `SERVER_PORT` | 8080 | HTTP server port |
| `SERVER_SERVLET_CONTEXT_PATH` | / | Context path for application |

### application.yml Configuration

```yaml
spring:
  application:
    name: swarm-research
  webflux:
    base-path: /api

server:
  port: ${SERVER_PORT:8080}
  servlet:
    context-path: ${SERVER_SERVLET_CONTEXT_PATH:/}

neo4j:
  uri: ${NEO4J_URI:neo4j://localhost:7687}
  username: ${NEO4J_USERNAME:neo4j}
  password: ${NEO4J_PASSWORD:password}

llm:
  openai:
    api-key: ${OPENAI_API_KEY:}
    model: gpt-4

management:
  endpoints:
    web:
      exposure:
        include: health,metrics,info,env
  endpoint:
    health:
      show-details: always
  metrics:
    export:
      simple:
        enabled: true
```

---

## Monitoring & Observability

### Health Check

```bash
curl http://localhost:8080/api/actuator/health
```

Response (UP):
```json
{
  "status": "UP",
  "components": {
    "neo4j": {
      "status": "UP"
    }
  }
}
```

### Metrics

```bash
curl http://localhost:8080/api/actuator/metrics
```

### Application Info

```bash
curl http://localhost:8080/api/actuator/info
```

### Environment

```bash
curl http://localhost:8080/api/actuator/env
```

### Logs

**Docker logs**:
```bash
docker-compose logs -f swarm-research
```

**Local logs**:
```bash
tail -f logs/application.log
```

---

## Troubleshooting

| Issue | Solution |
|-------|----------|
| Neo4j connection fails | Verify Neo4j is running; check URI, username, password |
| LLM API timeout | Increase timeout in application.yml; check OpenAI API quota |
| High memory usage | Virtual threads are lightweight; monitor with JVM tools |
| Port already in use | Change SERVER_PORT or kill existing process |
| Docker build fails | Run `mvn clean package` first; verify Docker daemon |

### Common Errors

**Connection refused to Neo4j**:
```bash
docker-compose logs neo4j
docker ps | grep neo4j
```

**Application won't start**:
```bash
mvn spring-boot:run -X
# Check logs for specific errors
```

**Event streaming not working**:
- Verify browser supports EventSource
- Check WebFlux configuration
- Verify `/api/swarm/{queryId}/events` endpoint is accessible

---

## Scaling

### Horizontal Scaling

Deploy multiple instances behind a load balancer (nginx, HAProxy):

```bash
# Start multiple instances
docker-compose up -d --scale swarm-research=3
```

### Vertical Scaling

Increase JVM heap size:

```bash
java -Xmx2g -Xms1g -jar target/swarm-research-1.0.0.jar
```

### Neo4j Scaling

Add replicas for high availability:

```yaml
# docker-compose.yml
neo4j:
  environment:
    NEO4J_INITIAL_SERVER_MODE_CONSTRAINT: REQUIRE_SERVER_SETTING
    NEO4J_dbms_cluster_discovery_type: DNS
```

---

## Backup & Recovery

### Backup Neo4j Database

```bash
# Using Docker
docker exec swarm-neo4j neo4j-admin database backup --to-path /backups neo4j

# Export data
docker exec swarm-neo4j neo4j-admin database export --output-path /backups full-backup.dump neo4j
```

### Restore Neo4j Database

```bash
# Using dump file
docker exec swarm-neo4j neo4j-admin database restore --from-path /backups full-backup.dump neo4j
```

---

## Performance Tuning

### JVM Tuning

```bash
java \
  -Xmx2g \
  -Xms1g \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=200 \
  -XX:+PreferContainerized \
  -jar target/swarm-research-1.0.0.jar
```

### Thread Pool Configuration

Adjust in `application.yml`:

```yaml
spring:
  task:
    execution:
      pool:
        core-size: 8
        max-size: 16
        queue-capacity: 100
```

### Neo4j Connection Pool

```yaml
neo4j:
  pool:
    max-connection-pool-size: 100
    min-connection-pool-size: 10
```

---

## Security

### HTTPS Setup

1. **Generate certificate**:
   ```bash
   keytool -genkey -alias tomcat -storetype PKCS12 -keystore keystore.p12
   ```

2. **Configure in application.yml**:
   ```yaml
   server:
     ssl:
       key-store: keystore.p12
       key-store-password: your-password
       key-store-type: PKCS12
     port: 8443
   ```

### API Key Security

- Store `OPENAI_API_KEY` in environment variables or secrets manager
- Never commit to version control
- Use Docker secrets in production:

```bash
echo "your-key" | docker secret create openai-key -
```

### Neo4j Authentication

- Change default password from "password"
- Use strong passwords in production
- Enable Bolt SSL: `NEO4J_dbms_bolt_tls_enabled=true`

---

## ✅ Verification Checklist

- [ ] Build succeeds: `mvn clean package`
- [ ] JAR runs: `java -jar target/swarm-research-1.0.0.jar`
- [ ] Health endpoint UP: `curl http://localhost:8080/api/actuator/health`
- [ ] Dashboard loads: `http://localhost:8080`
- [ ] Neo4j accessible: `http://localhost:7474`
- [ ] Docker image builds: `docker-compose build`
- [ ] Services start: `docker-compose up -d`
- [ ] Integration tests pass: `mvn test`

---

## 📊 Monitoring Dashboard (Optional)

Set up monitoring with:
- **Prometheus**: Scrape `/api/actuator/prometheus` (add micrometer-prometheus dependency)
- **Grafana**: Visualize metrics
- **ELK Stack**: Centralized logging

---

## Support & Debugging

### Get System Information

```bash
curl http://localhost:8080/api/actuator/info | jq .
```

### Check Neo4j Connection

```bash
curl -u neo4j:password http://localhost:7474/db/neo4j/query -d "MATCH (n) RETURN count(n)"
```

### View Application Logs

```bash
# Filter for errors
docker-compose logs swarm-research | grep ERROR

# Follow in real-time
docker-compose logs -f swarm-research
```

---

**Created**: May 2026  
**Last Updated**: May 2026  
**Maintained By**: Development Team

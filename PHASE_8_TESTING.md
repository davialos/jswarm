# PHASE 8: INTEGRATION TESTING & DEPLOYMENT

**Objective**: E2E tests, packaging, Docker, deployment docs  
**Estimated Time**: 5–7 days  
**Depends On**: All phases (1–7)  
**Status**: ⬜ NOT STARTED

---

## ✅ CHECKLIST

- [ ] End-to-end integration tests
- [ ] Performance tests (10+ concurrent queries)
- [ ] Error recovery tests
- [ ] Build fat JAR (`mvn clean package`)
- [ ] Create Dockerfile
- [ ] Create docker-compose.yml
- [ ] Write deployment documentation
- [ ] Configure Spring Boot Actuator
- [ ] Final smoke test

---

## 🧪 INTEGRATION TESTS

**File**: `src/test/java/com/swarmresearch/SwarmIntegrationTest.java`

```java
package com.swarmresearch;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.Neo4jContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public class SwarmIntegrationTest {
    
    @Container
    static Neo4jContainer<?> neo4j = new Neo4jContainer<>("neo4j:5.24")
        .withAdminPassword("test-password");
    
    @Autowired
    private WebTestClient webTestClient;
    
    @Autowired
    private Neo4jContextStore contextStore;
    
    @Test
    void testFullResearchCycle() throws Exception {
        // 1. Start research
        String queryText = "AI Safety Risks";
        
        var response = webTestClient.post()
            .uri("/api/swarm/start-research")
            .bodyValue(queryText)
            .exchange()
            .expectStatus().isOk()
            .expectJsonPath("$.queryId").isNotEmpty()
            .returnResult(String.class);
        
        String queryId = extractQueryId(response);
        assertNotNull(queryId);
        
        // 2. Verify Query created in Neo4j
        var query = contextStore.getQuery(queryId);
        assertTrue(query.isPresent());
        assertEquals(queryText, query.get().getText());
        
        // 3. Subscribe to events
        webTestClient.get()
            .uri("/api/swarm/{queryId}/events", queryId)
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType("text/event-stream;charset=UTF-8");
        
        // 4. Verify Neo4j state after execution
        Thread.sleep(5000);  // Wait for async execution
        
        var cycles = contextStore.getCyclesByQuery(queryId);
        assertTrue(!cycles.isEmpty(), "At least one research cycle should be created");
    }
    
    @Test
    void testErrorHandling() {
        webTestClient.post()
            .uri("/api/swarm/start-research")
            .bodyValue("")  // Empty query
            .exchange()
            .expectStatus().is4xxClientError();
    }
    
    @Test
    void testHumanReviewFlow() {
        // 1. Start research
        // 2. Wait for HUMAN_REVIEW_NEEDED event
        // 3. Call GET /api/swarm/{queryId}/human-review
        // 4. Submit decision via POST
        // 5. Verify execution resumes
    }
    
    private String extractQueryId(WebTestClient.BodySpec<String, ?> response) {
        // Parse JSON response to extract queryId
        return "test-query-id";
    }
}
```

---

## 📦 BUILD & PACKAGING

### **pom.xml Build Configuration**

Ensure pom.xml includes:

```xml
<build>
    <plugins>
        <!-- Spring Boot Maven Plugin -->
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
            <version>3.3.0</version>
        </plugin>

        <!-- Shade Plugin (Fat JAR) -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-shade-plugin</artifactId>
            <version>3.5.0</version>
            <executions>
                <execution>
                    <phase>package</phase>
                    <goals>
                        <goal>shade</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

**Build command**:
```bash
mvn clean package -DskipTests
# Output: target/swarm-research-1.0.0.jar
```

---

## 🐳 DOCKER SETUP

### **Dockerfile**

**File**: `Dockerfile`

```dockerfile
FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

# Copy built JAR
COPY target/swarm-research-1.0.0.jar app.jar

# Environment variables
ENV NEO4J_URI=neo4j://neo4j:7687
ENV NEO4J_USERNAME=neo4j
ENV NEO4J_PASSWORD=password
ENV OPENAI_API_KEY=
ENV SERVER_PORT=8080

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### **docker-compose.yml**

**File**: `docker-compose.yml`

```yaml
version: '3.8'

services:
  neo4j:
    image: neo4j:5.24
    container_name: swarm-neo4j
    ports:
      - "7687:7687"
      - "7474:7474"
    environment:
      NEO4J_AUTH: neo4j/password
      NEO4J_INITIAL_SERVER_MODE_CONSTRAINT: REQUIRE_SERVER_SETTING
    volumes:
      - neo4j-data:/var/lib/neo4j/data
      - neo4j-logs:/var/lib/neo4j/logs
    networks:
      - swarm-network

  swarm-research:
    build: .
    container_name: swarm-research
    depends_on:
      - neo4j
    ports:
      - "8080:8080"
    environment:
      NEO4J_URI: neo4j://neo4j:7687
      NEO4J_USERNAME: neo4j
      NEO4J_PASSWORD: password
      OPENAI_API_KEY: ${OPENAI_API_KEY}
      SERVER_PORT: 8080
    networks:
      - swarm-network
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/api/actuator/health"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s

volumes:
  neo4j-data:
  neo4j-logs:

networks:
  swarm-network:
    driver: bridge
```

### **Build & Run Docker**

```bash
# Build image
docker-compose build

# Start services
docker-compose up -d

# View logs
docker-compose logs -f swarm-research

# Stop services
docker-compose down
```

---

## 📝 DEPLOYMENT DOCUMENTATION

### **DEPLOYMENT.md**

**File**: `DEPLOYMENT.md`

```markdown
# Deployment Guide: Swarm-of-Swarms Research Engine

## Prerequisites

- Java 21+ (or Docker)
- Neo4j 5.x
- OpenAI API key
- 2GB RAM minimum

## Local Development

### Setup

1. Clone repository:
   \`\`\`bash
   git clone https://github.com/your-org/swarm-research.git
   cd swarm-research
   \`\`\`

2. Configure environment:
   \`\`\`bash
   cat > .env << EOF
   NEO4J_URI=neo4j://localhost:7687
   NEO4J_USERNAME=neo4j
   NEO4J_PASSWORD=password
   OPENAI_API_KEY=your_openai_key_here
   EOF
   \`\`\`

3. Start Neo4j:
   \`\`\`bash
   docker run -d \\
     --name swarm-neo4j \\
     -p 7687:7687 \\
     -e NEO4J_AUTH=neo4j/password \\
     neo4j:5.24
   \`\`\`

4. Build and run:
   \`\`\`bash
   mvn clean install
   mvn spring-boot:run
   \`\`\`

5. Access dashboard:
   ```
   http://localhost:8080
   ```

## Production Deployment

### Docker Compose (Recommended)

\`\`\`bash
# Build
docker-compose build

# Start
OPENAI_API_KEY=your_key docker-compose up -d

# Verify health
curl http://localhost:8080/api/actuator/health
\`\`\`

### Kubernetes (Optional)

See `k8s/` directory for manifests.

## Configuration

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `NEO4J_URI` | neo4j://localhost:7687 | Neo4j connection |
| `NEO4J_USERNAME` | neo4j | Neo4j user |
| `NEO4J_PASSWORD` | password | Neo4j password |
| `OPENAI_API_KEY` | - | OpenAI API key (required) |
| `SERVER_PORT` | 8080 | HTTP port |

### application.yml

See `src/main/resources/application.yml` for full config.

## Monitoring

### Health Check

\`\`\`bash
curl http://localhost:8080/api/actuator/health
\`\`\`

### Metrics

\`\`\`bash
curl http://localhost:8080/api/actuator/metrics
\`\`\`

### Logs

\`\`\`bash
# Docker
docker-compose logs -f swarm-research

# Local
tail -f logs/application.log
\`\`\`

## Troubleshooting

| Issue | Solution |
|-------|----------|
| Neo4j connection fails | Verify Neo4j is running; check URI, user, password |
| LLM API timeout | Increase timeout in application.yml; check OpenAI API quota |
| High memory usage | Virtual threads are lightweight; monitor with JMX |

## Scaling

- **Horizontal**: Deploy multiple instances behind load balancer
- **Vertical**: Increase -Xmx JVM heap size
- **Neo4j**: Add replicas for HA setup

## Backup & Recovery

\`\`\`bash
# Backup Neo4j
docker exec swarm-neo4j neo4j-admin database backup --to-path /backups

# Restore
docker exec swarm-neo4j neo4j-admin database restore <backup-file>
\`\`\`
```

---

## ✅ VERIFICATION STEPS

1. **Build JAR**
   ```bash
   mvn clean package -DskipTests
   ls -lh target/swarm-research-1.0.0.jar
   ```

2. **Test JAR execution**
   ```bash
   java -jar target/swarm-research-1.0.0.jar
   # Should start without errors, listen on 8080
   ```

3. **Test Docker build**
   ```bash
   docker-compose build
   docker-compose up -d
   curl http://localhost:8080/api/actuator/health
   ```

4. **Run integration tests**
   ```bash
   mvn test -Dtest=SwarmIntegrationTest
   ```

5. **Manual E2E test**
   - Start application
   - Open http://localhost:8080
   - Enter query
   - Verify full workflow
   - Check Neo4j: `http://localhost:7474`

---

## 📊 SPRING BOOT ACTUATOR

**Configure** in `application.yml`:

```yaml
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

**Available endpoints**:
- `/api/actuator/health` — application health
- `/api/actuator/metrics` — performance metrics
- `/api/actuator/info` — application info
- `/api/actuator/env` — environment variables

---

## 🎯 SUCCESS CRITERIA

- [ ] Fat JAR builds without errors
- [ ] JAR runs successfully
- [ ] Docker image builds
- [ ] Docker Compose starts all services
- [ ] Health endpoint returns UP
- [ ] Integration tests pass
- [ ] Manual E2E flow works
- [ ] Documentation complete

---

## 🚀 PRODUCTION CHECKLIST

- [ ] OPENAI_API_KEY set in production environment
- [ ] Neo4j configured with persistent storage
- [ ] Backups configured
- [ ] Logging configured (log aggregation)
- [ ] Monitoring configured (metrics collection)
- [ ] Rate limiting configured
- [ ] Security: HTTPS enabled
- [ ] Performance tuning: JVM heap, thread pool sizes

---

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________

---

## 📞 SUPPORT

For issues, check:
1. Logs: `docker-compose logs swarm-research`
2. Neo4j UI: `http://localhost:7474`
3. Health endpoint: `http://localhost:8080/api/actuator/health`

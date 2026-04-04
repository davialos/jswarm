# Swarm Research Engine - Setup Guide

## Phase 1: Project Bootstrap - COMPLETE ✓

### Environment Setup

#### Prerequisites
- Java 21.x (verified: OpenJDK Temurin-21.0.5)
- Maven 3.9.15 (installed at: C:\Users\aitia\maven\current)
- Neo4j 5.24 Community Edition

#### Project Structure
```
swarm-research/
├── pom.xml (Maven configuration)
├── src/
│   ├── main/
│   │   ├── java/com/swarmresearch/
│   │   │   └── SwarmApplication.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── neo4j-schema.cypher
│   │       ├── prompts/
│   │       └── static/
│   └── test/
│       └── java/com/swarmresearch/
│           └── Neo4jConnectionTest.java
├── target/ (Maven build output)
└── .gitignore
```

### Build Status
- ✅ Maven build successful
- ✅ All dependencies resolved
- ✅ JAR artifacts created (64MB executable)

### Next: Neo4j Setup

**Option 1: Docker (Recommended)**
```bash
docker pull neo4j:5.24
docker run \
  --name neo4j-swarm \
  -p 7687:7687 \
  -p 7474:7474 \
  -e NEO4J_AUTH=neo4j/password \
  -d \
  neo4j:5.24
```

**Option 2: Standalone Installation**
1. Download from https://neo4j.com/download/
2. Extract and run: `./bin/neo4j start`
3. Access browser: http://localhost:7474
4. Login: neo4j / password

### Verify Neo4j Connection
```bash
mvn test -Dtest=Neo4jConnectionTest
```

### Run Application
```bash
mvn spring-boot:run
# OR
/c/Users/aitia/maven/current/bin/mvn spring-boot:run
```

Expected output:
```
Tomcat started on port(s): 8080
Started SwarmApplication in X.XXX seconds
```

### Verify Actuator Health
```bash
curl http://localhost:8080/api/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "neo4jHealthIndicator": {
      "status": "UP"
    }
  }
}
```

---

## Next Phase
Proceed to **PHASE 2: Neo4j Schema Design & Implementation**
- Implement Neo4jContextStore
- Create schema validation tests
- Verify GraphRAG entity linking

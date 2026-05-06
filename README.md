# jswarm — Swarm-of-Swarms Deep Research Engine

A multi-agent research system that overcomes AI hallucinations and single-perspective bias by spawning specialized agents, consolidating findings, adversarially verifying results, and routing edge cases to human experts.

**Status**: ✅ All phases complete (Phases 1–8)  
**Last Updated**: May 6, 2026

---

## 🎯 What It Does

jswarm takes a user query and:

1. **Diversifies perspectives** — spawns 3–4 specialized Prospector agents (academic, social, technical) that research in parallel
2. **Consolidates findings** — merges results into a unified narrative via an Orchestrator
3. **Adversarially verifies** — runs Skeptic agents that hunt for hallucinations, inconsistencies, and missing citations
4. **Human-gates uncertain results** — pauses at a 0.6–0.8 confidence threshold for expert review
5. **Produces verified facts** — returns high-confidence research backed by diverse evidence

**Example**: Query "AI Safety Risks" → 350s total → 12 findings → 3 challenges → 1 human review → 8 verified facts with citations.

---

## 🏗️ System Architecture

```mermaid
graph TD
    A["User Query"] -->|"AI Safety Risks?"| B["DynamicDiversificationNode"]
    B -->|"Create ResearchCycle"| C["ProspectorSwarmNode<br/>Virtual Threads"]
    C -->|"Academic Agent"| D1["🔍 Search peer reviews"]
    C -->|"Social Agent"| D2["🔍 Gather sentiment"]
    C -->|"Technical Agent"| D3["🔍 Deep tech specs"]
    D1 --> E["OrchestratorNode"]
    D2 --> E
    D3 --> E
    E -->|"Synthesize draft"| F["DevilsAdvocateNode<br/>Skeptic Agents"]
    F -->|"Hunt weaknesses"| G["VerificationDecisionNode"]
    G -->|"Score > 0.8"| H["✅ VerifyNode"]
    G -->|"Score < 0.8"| I["🔴 HumanReviewNode"]
    H --> J["Output: VerifiedFacts"]
    I --> J
    K["Neo4j Knowledge Graph"] -.->|"Stores findings,<br/>challenges,<br/>verified facts"| E
    K -.-> F
    K -.-> H
    L["SwarmEventBus"] -.->|"Real-time SSE<br/>to frontend"| A
    E -.-> L
    F -.-> L
    H -.-> L
```

### Data Flow

```mermaid
flowchart LR
    A["Agent Results"]
    -->|"Finding{type, confidence, source}"| B["Neo4j<br/>Knowledge Graph"]
    B -->|"Query by cycle"| C["Orchestrator"]
    C -->|"Draft narrative"| D["Skeptic Agents"]
    D -->|"Challenge{type, severity}"| B
    B -->|"Score findings"| E["VerificationDecision"]
    E -->|"Create if score > 0.8"| F["VerifiedFact<br/>{evidence, reviewerNotes}"]
    F -->|"Stream via SSE"| G["Frontend UI"]
```

---

## 🚀 Key Features

- **Parallel research** — Virtual Threads spawn 3–4 agents concurrently; ~35s per cycle
- **Diverse angles** — Academic, social, technical perspectives in one result
- **Adversarial verification** — Skeptic agents challenge findings for rigor
- **Human-in-the-loop** — Confidence threshold (0.6–0.8) routes uncertain queries to experts
- **Real-time streaming** — SSE pushes agent status, findings, and decisions to browser
- **Neo4j knowledge graph** — Findings linked across cycles for entity linking and relationships
- **Fully documented** — 8-phase implementation with architecture decisions at every step

---

## 🛠️ Technology Stack

| Component | Technology | Why |
|-----------|-----------|-----|
| **Language** | Java 21 | Virtual Threads (Project Loom) for lightweight concurrency |
| **Web Framework** | Spring WebFlux | Async, non-blocking, SSE support |
| **Orchestration** | LangGraph4j | State machine + DAG execution for agent workflows |
| **Concurrency** | Virtual Threads | 1000s of agents with ~100KB each vs ~1MB traditional threads |
| **Knowledge Store** | Neo4j 5.24 | Graph database for entity linking and relationships |
| **Streaming** | Server-Sent Events | Real-time push to browser; no polling |
| **Build** | Maven 3.9+ | Shade plugin for fat JAR; Spring Boot plugin |
| **Containerization** | Docker + Compose | Reproducible local and production environments |
| **LLM Integration** | OpenAI API | Specialized prompts per agent role |

---

## 📁 Project Structure

```
jswarm/
├── src/main/java/com/swarmresearch/
│   ├── concurrency/              # Virtual Threads executor & coordination
│   │   └── ParallelAgentExecutor.java
│   ├── domain/                   # Business logic and entities
│   │   ├── context/              # FindingContext, ResearchState, etc.
│   │   └── Agent.java
│   ├── infrastructure/           # External integrations
│   │   ├── Neo4jContextStore.java
│   │   └── OpenAIClient.java
│   ├── orchestration/            # LangGraph4j workflow nodes
│   │   ├── SwarmOrchestrator.java
│   │   └── nodes/
│   │       ├── DynamicDiversificationNode.java
│   │       ├── ProspectorSwarmNode.java
│   │       ├── OrchestratorNode.java
│   │       ├── DevilsAdvocateNode.java
│   │       ├── VerificationDecisionNode.java
│   │       ├── VerifyNode.java
│   │       ├── HumanReviewNode.java
│   │       └── RetryResearchNode.java
│   ├── streaming/                # Event bus for real-time updates
│   │   ├── SwarmEventBus.java
│   │   └── SwarmEvent.java
│   ├── web/                      # Spring WebFlux controllers
│   │   └── SwarmController.java
│   └── SwarmApplication.java
├── src/main/resources/
│   ├── application.yml           # Spring Boot configuration
│   ├── static/                   # Frontend (HTML, CSS, JS)
│   └── prompts/                  # LLM system prompts per agent
├── src/test/java/                # Unit and integration tests
├── pom.xml                       # Maven dependencies
├── Dockerfile                    # Docker image definition
├── docker-compose.yml            # Multi-service orchestration
├── PROJECT_OVERVIEW.md           # Comprehensive architecture doc
├── PHASE_1_BOOTSTRAP.md → PHASE_8_TESTING.md
├── DEPLOYMENT.md                 # Production deployment guide
└── README.md                     # This file

```

---

## ⚡ Prerequisites

- **Java 21+** — Virtual Threads require Java 21 or later
- **Maven 3.9+** — For building the project
- **Docker & Docker Compose** — For containerized Neo4j + app
- **OpenAI API Key** — Required for LLM calls
- **Git** — For version control
- **2GB RAM minimum** — Recommended for development

### Check Prerequisites

```bash
java -version              # Should show Java 21+
mvn -version               # Should show 3.9+
docker --version           # Should show Docker 20.10+
docker-compose --version   # Should show 2.x+
```

---

## 🔧 Local Setup Guide

### 1. Clone the Repository

```bash
git clone https://github.com/your-org/jswarm.git
cd jswarm
```

### 2. Set Environment Variables

Create a `.env` file in the project root:

```bash
cat > .env << 'EOF'
NEO4J_URI=neo4j://localhost:7687
NEO4J_USERNAME=neo4j
NEO4J_PASSWORD=password
OPENAI_API_KEY=sk-your-api-key-here
SERVER_PORT=8080
EOF
```

Replace `sk-your-api-key-here` with your actual OpenAI API key from [platform.openai.com](https://platform.openai.com).

### 3. Start Neo4j

```bash
docker run -d \
  --name swarm-neo4j \
  -p 7687:7687 \
  -p 7474:7474 \
  -e NEO4J_AUTH=neo4j/password \
  neo4j:5.24
```

Verify Neo4j is running:
- Browser: http://localhost:7474
- Credentials: neo4j / password

### 4. Build the Project

```bash
mvn clean install
```

This will:
- Compile all source code
- Run unit tests
- Download dependencies
- Create `target/swarm-research-1.0.0.jar`

### 5. Run the Application

**Option A: Direct JAR**
```bash
java -jar target/swarm-research-1.0.0.jar
```

**Option B: Maven Spring Boot**
```bash
mvn spring-boot:run
```

**Option C: Docker Compose** (recommended for full stack)
```bash
docker-compose build
docker-compose up -d
```

### 6. Verify Installation

```bash
# Health check
curl http://localhost:8080/api/actuator/health

# Should return:
# {"status":"UP"}
```

Access the dashboard:
- **UI**: http://localhost:8080
- **Neo4j Browser**: http://localhost:7474 (credentials: neo4j/password)
- **API Docs**: http://localhost:8080/api/actuator/metrics

---

## 🚀 Building and Running

### Development Workflow

```bash
# 1. Make changes to code
vim src/main/java/com/swarmresearch/...

# 2. Compile and test
mvn clean test

# 3. Build fat JAR
mvn clean package -DskipTests

# 4. Run locally
java -jar target/swarm-research-1.0.0.jar
```

### Common Commands

```bash
# Run only tests
mvn test

# Build without running tests
mvn clean package -DskipTests

# View Maven dependency tree
mvn dependency:tree

# Check for dependency vulnerabilities
mvn org.owasp:dependency-check-maven:check

# Clean build artifacts
mvn clean
```

---

## 🐳 Docker Deployment

### Docker Compose (Full Stack)

```bash
# Build images
docker-compose build

# Start all services (Neo4j + App)
docker-compose up -d

# View logs
docker-compose logs -f swarm-research

# Stop all services
docker-compose down

# Clean up (remove volumes)
docker-compose down -v
```

### Environment Variables in Docker

Edit `docker-compose.yml` to add secrets:

```yaml
environment:
  NEO4J_URI: neo4j://neo4j:7687
  NEO4J_USERNAME: neo4j
  NEO4J_PASSWORD: password
  OPENAI_API_KEY: ${OPENAI_API_KEY}  # From host .env
  SERVER_PORT: 8080
```

Run with:
```bash
OPENAI_API_KEY=sk-... docker-compose up -d
```

---

## 📡 API Endpoints

### Core Research API

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/swarm/start-research` | POST | Start a research cycle |
| `/api/swarm/{queryId}/events` | GET | Subscribe to real-time events (SSE) |
| `/api/swarm/{queryId}/status` | GET | Get current workflow status |
| `/api/swarm/{queryId}/findings` | GET | Retrieve all findings for a query |
| `/api/swarm/{queryId}/verified-facts` | GET | Get verified facts after completion |

### Health & Monitoring

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/actuator/health` | GET | Application health check |
| `/api/actuator/metrics` | GET | Performance metrics |
| `/api/actuator/info` | GET | Application info |

### Example: Start Research

```bash
curl -X POST http://localhost:8080/api/swarm/start-research \
  -H "Content-Type: application/json" \
  -d '{"query": "What are the latest AI safety risks?"}'

# Response:
# {
#   "queryId": "550e8400-e29b-41d4-a716-446655440000",
#   "userQuery": "What are the latest AI safety risks?",
#   "status": "PROSPECTORS_ACTIVE"
# }
```

### Example: Subscribe to Events

```bash
curl -N http://localhost:8080/api/swarm/550e8400-e29b-41d4-a716-446655440000/events

# Streams events (SSE format):
# data: {"eventType":"AGENT_STARTED","agentId":"Prospector-Academic-001"}
# data: {"eventType":"FINDING_DISCOVERED","findingId":"f1","confidence":0.95}
# data: {"eventType":"CYCLE_COMPLETE","totalFindings":12}
```

---

## 💡 Usage Examples

### 1. Research via cURL

```bash
#!/bin/bash
set -e

QUERY="What are the implications of quantum computing on cryptography?"

# Start research
RESPONSE=$(curl -s -X POST http://localhost:8080/api/swarm/start-research \
  -H "Content-Type: application/json" \
  -d "{\"query\": \"$QUERY\"}")

QUERY_ID=$(echo "$RESPONSE" | jq -r '.queryId')
echo "Research started: $QUERY_ID"

# Wait for completion
sleep 10

# Get verified facts
curl -s http://localhost:8080/api/swarm/$QUERY_ID/verified-facts | jq .
```

### 2. Real-time Monitoring

Open browser console:

```javascript
const queryId = '550e8400-e29b-41d4-a716-446655440000';
const eventSource = new EventSource(`/api/swarm/${queryId}/events`);

eventSource.onmessage = (e) => {
  const event = JSON.parse(e.data);
  console.log(`[${event.eventType}]`, event);
};

eventSource.onerror = (e) => {
  console.error('SSE error', e);
  eventSource.close();
};
```

---

## 📚 Documentation

| Document | Focus |
|----------|-------|
| **[PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md)** | Full architecture, schema, design principles |
| **[DEPLOYMENT.md](DEPLOYMENT.md)** | Production setup, monitoring, scaling, troubleshooting |
| **PHASE_1_BOOTSTRAP.md** → **PHASE_8_TESTING.md** | Implementation details for each phase |

Each PHASE file documents:
- Objectives and dependencies
- Code structure and key classes
- Testing approach
- Known issues and solutions

---

## 🧪 Testing

### Unit Tests

```bash
mvn test
```

### Integration Tests (with Testcontainers)

```bash
mvn test -Dtest=SwarmIntegrationTest
```

### Test Coverage

```bash
mvn clean test jacoco:report
open target/site/jacoco/index.html
```

---

## 🔍 Troubleshooting

### Neo4j Connection Failed

```bash
# Check Neo4j is running
docker ps | grep neo4j

# Verify credentials
docker exec swarm-neo4j cypher-shell -u neo4j -p password "MATCH (n) RETURN COUNT(n)"

# View Neo4j logs
docker logs swarm-neo4j
```

### Application Won't Start

```bash
# Check logs
docker-compose logs swarm-research

# Verify environment variables
env | grep NEO4J
echo $OPENAI_API_KEY

# Check if ports are in use
lsof -i :8080
lsof -i :7687
```

### LLM API Timeout

Increase timeout in `application.yml`:

```yaml
openai:
  api:
    timeout-seconds: 60
```

### Out of Memory

Increase JVM heap:

```bash
java -Xmx2g -Xms1g -jar target/swarm-research-1.0.0.jar
```

---

## 🤝 Contributing

### Development Setup

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature`
3. Make changes and add tests
4. Run `mvn clean test` to verify
5. Commit with clear messages
6. Push and open a pull request

### Code Style

- Follow Google Java Style Guide
- Format with `mvn spotless:apply`
- Run static analysis: `mvn checkstyle:check`

### Adding a New Agent Role

1. Create agent class in `src/main/java/com/swarmresearch/orchestration/nodes/`
2. Implement the agent interface with `execute(state)` method
3. Add prompt template in `src/main/resources/prompts/`
4. Register in `SwarmOrchestrator` constructor
5. Add tests in `src/test/java/`
6. Update `PROJECT_OVERVIEW.md` with new role

---

## 📊 Architecture Decisions

Key decisions documented in each PHASE file:

- **Phase 1**: Project bootstrap, Maven setup, Neo4j schema design
- **Phase 2**: LangGraph4j orchestration and state management
- **Phase 3**: Virtual Threads for concurrent agent execution
- **Phase 4**: Specialization prompts for diverse agent roles
- **Phase 5**: Adversarial verification with Skeptic agents
- **Phase 6**: WebFlux streaming with SSE and event bus
- **Phase 7**: Human-in-the-loop decision routing
- **Phase 8**: Integration tests, Docker, deployment guide

---

## 📖 References

- [Java 21 Virtual Threads](https://openjdk.org/jeps/425)
- [Spring WebFlux](https://spring.io/projects/spring-webflux)
- [LangGraph4j](https://github.com/langchain4j/langgraph4j)
- [Neo4j Java Driver](https://github.com/neo4j/neo4j-java-driver)
- [Reactor Framework](https://projectreactor.io/)
- [OpenAI API](https://platform.openai.com/docs)

---

## 📄 License

This project is provided as-is for research and educational purposes.

---

## 🎯 Next Steps

- **Deploy to production**: See [DEPLOYMENT.md](DEPLOYMENT.md)
- **Customize prompts**: Edit `src/main/resources/prompts/`
- **Scale to 10+ agents**: Configure virtual thread pool size
- **Add new agent role**: Follow "Adding a New Agent Role" in Contributing
- **Integrate with external APIs**: Extend infrastructure layer

---

**Questions?** Check [DEPLOYMENT.md](DEPLOYMENT.md) for troubleshooting or review the PHASE files for implementation details.

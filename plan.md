# IMPLEMENTATION PLAN
**Project**: Deep Research Workflow using LangGraph4j, Neo4j, Spring WebFlux, Java 21 Virtual Threads  

## IMPLEMENTATION PHASES

### **PHASE 1: PROJECT BOOTSTRAP & DEPENDENCIES**
**Objective**: Initialize Maven project, declare dependencies, local Neo4j  

**Key Deliverables**:
- Maven project structure initialized
- `pom.xml` with Java 21, Spring Boot 3.3, LangGraph4j, Neo4j driver
- `application.yml` configured
- Local Neo4j running and testable
- Git repo ready for commits

---

### **PHASE 2: NEO4J SCHEMA DESIGN**
**Objective**: Design knowledge graph schema; implement `Neo4jContextStore`  

**Key Deliverables**:
- Neo4j schema defined (Query, ResearchCycle, Agent, Finding, SkepticChallenge, VerifiedFact nodes)
- Relationships defined (SPAWNS, INCLUDES, DISCOVERS, CHALLENGED_BY, VERIFIED_AS, LINKS_TO)
- `Neo4jContextStore` CRUD operations implemented
- GraphRAG lookup for entity linking
- Integration tests passing

---

### **PHASE 3: AGENT ROLE DEFINITIONS & SYSTEM PROMPTS**
**Objective**: Define 3–4 agent personas; system prompts in resource files  

**Key Deliverables**:
- `src/main/resources/prompts/prospector-academic.txt`
- `src/main/resources/prompts/prospector-social.txt`
- `src/main/resources/prompts/prospector-technical.txt`
- `src/main/resources/prompts/skeptic-logical.txt`
- `AgentRole` enum defined
- `PromptLoader` utility implemented
- `AgentPromptProvider` service implemented

---

### **PHASE 4: LANGGRAPH4J STATE GRAPH ORCHESTRATION**
**Objective**: Core orchestration logic; StateGraph with nodes for swarm orchestration  

**Key Deliverables**:
- `SwarmState` data class defined
- `DynamicDiversificationNode` spawns Prospector agents
- `ProspectorSwarmNode` placeholder for phase 5 integration
- `OrchestratorNode` consolidates findings
- `DevilsAdvocateNode` spawns Skeptic agents
- `VerificationDecisionNode` routes based on score
- `VerifyNode`, `HumanReviewNode`, `RetryResearchNode` implemented
- Full StateGraph with edges and conditional routing
- Unit tests for each node in isolation
- Integration tests for happy-path execution

---

### **PHASE 5: VIRTUAL THREADS & CONCURRENCY LAYER**
**Objective**: Parallel agent execution using Java 21 Virtual Threads  

**Key Deliverables**:
- `VirtualThreadExecutorFactory` with unbounded virtual thread pool
- `ParallelAgentExecutor` runs agents concurrently
- `LLMProvider` interface (abstraction for LLM calls)
- `OpenAILLMProvider` implementation with retries
- Timeout handling (30s per agent, continue on failure)
- ProspectorSwarmNode integrated with parallel execution
- Monitoring/metrics for active threads
- Concurrency tests (happy path, timeout, error)

---

### **PHASE 6: WEBFLUX REAL-TIME EVENT STREAMING (SSE)**
**Objective**: Spring WebFlux endpoints for live agent status via Server-Sent Events  

**Key Deliverables**:
- `SwarmEvent` data class (eventType, timestamp, data)
- `SwarmEventBus` pub-sub for in-memory event routing
- `SwarmController` with REST endpoints
  - `POST /api/swarm/start-research` — start research
  - `GET /api/swarm/{queryId}/events` — SSE stream
  - `GET /api/swarm/{queryId}/human-review` — retrieve HITL state
  - `POST /api/swarm/{queryId}/human-review` — submit review decision
- Event emission integrated into SwarmOrchestrator nodes
- HITL resume logic using LangGraph4j `interrupt_before`
- Controller tests with SSE stream verification

---

### **PHASE 7: CHAT-STYLE DASHBOARD UI**
**Objective**: Real-time frontend dashboard with agent status + logs + human review  

**Key Deliverables**:
- `src/main/resources/static/index.html` — main dashboard
- `src/main/resources/static/styles.css` — styling
- `src/main/resources/static/app.js` — EventSource + DOM logic
- Query input form
- Agent status panel (real-time updates)
- Real-time log (chat-like)
- Human review modal (HITL)
- Browser manual testing done

---

### **PHASE 8: INTEGRATION TESTING & DEPLOYMENT**
**Objective**: E2E tests, packaging, Docker, deployment docs  

**Key Deliverables**:
- `SwarmIntegrationTest` with Testcontainers
- E2E flow tested (research → findings → adversarial → human review)
- Performance tests (10+ concurrent queries)
- Error recovery tests
- Fat JAR builds successfully
- Docker image builds and runs
- Deployment documentation
- Spring Boot Actuator health + metrics endpoints
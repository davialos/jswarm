# IMPLEMENTATION INDEX
**Project**: Deep Research Workflow using LangGraph4j, Neo4j, Spring WebFlux, Java 21 Virtual Threads  
---
## 📋 QUICK START FOR CODING AGENTS

This index organizes the complete implementation plan into 8 phases. Each phase is a self-contained file with checklists, code scaffolds, and verification steps.

### **Project Overview**
- **What**: A "jswarm" research system where multiple AI agents (Prospectors) gather diverse research in parallel, an Orchestrator consolidates findings, and Skeptics verify the draft adversarially.
- **Why**: Prevents single-agent hallucinations, ensures 3D research coverage (academic + social + technical), adds human-in-the-loop for high-stakes decisions.
- **How**: LangGraph4j orchestrates the flow, Neo4j stores the knowledge graph, Virtual Threads run 50+ agents without OS exhaustion, WebFlux streams live status to a chat-style UI.

### **Key Constraints**
- ✅ Java 21 + Spring Boot 3.3+
- ✅ Neo4j Community Edition
- ✅ System prompts stored in `src/main/resources/prompts/` (not hardcoded)
- ✅ Chat-style UI with real-time logs + human review modal (no graph viz)

---

## 🚀 IMPLEMENTATION PHASES

### **PHASE 1: PROJECT BOOTSTRAP & DEPENDENCIES**
**Objective**: Initialize Maven project, declare dependencies, local Neo4j  
**Estimated Time**: 3–5 days  
**Blocks**: All subsequent phases  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_1_BOOTSTRAP.md](PHASE_1_BOOTSTRAP.md)**

**Key Deliverables**:
- [ ] Maven project structure initialized
- [ ] `pom.xml` with Java 21, Spring Boot 3.3, LangGraph4j, Neo4j driver
- [ ] `application.yml` configured
- [ ] Local Neo4j running and testable
- [ ] Git repo ready for commits

---

### **PHASE 2: NEO4J SCHEMA DESIGN**
**Objective**: Design knowledge graph schema; implement `Neo4jContextStore`  
**Estimated Time**: 5–7 days  
**Depends On**: Phase 1  
**Blocks**: Phases 3–8 (all agents write to this schema)  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_2_NEO4J_SCHEMA.md](PHASE_2_NEO4J_SCHEMA.md)**

**Key Deliverables**:
- [ ] Neo4j schema defined (Query, ResearchCycle, Agent, Finding, SkepticChallenge, VerifiedFact nodes)
- [ ] Relationships defined (SPAWNS, INCLUDES, DISCOVERS, CHALLENGED_BY, VERIFIED_AS, LINKS_TO)
- [ ] `Neo4jContextStore` CRUD operations implemented
- [ ] GraphRAG lookup for entity linking
- [ ] Integration tests passing

---

### **PHASE 3: AGENT ROLE DEFINITIONS & SYSTEM PROMPTS**
**Objective**: Define 3–4 agent personas; system prompts in resource files  
**Estimated Time**: 2–3 days  
**Depends On**: Phase 1  
**Blocks**: Phase 4 (LangGraph nodes reference these prompts)  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_3_AGENT_ROLES.md](PHASE_3_AGENT_ROLES.md)**

**Key Deliverables**:
- [ ] `src/main/resources/prompts/prospector-academic.txt`
- [ ] `src/main/resources/prompts/prospector-social.txt`
- [ ] `src/main/resources/prompts/prospector-technical.txt`
- [ ] `src/main/resources/prompts/skeptic-logical.txt`
- [ ] `AgentRole` enum defined
- [ ] `PromptLoader` utility implemented
- [ ] `AgentPromptProvider` service implemented

---

### **PHASE 4: LANGGRAPH4J STATE GRAPH ORCHESTRATION**
**Objective**: Core orchestration logic; StateGraph with nodes for swarm orchestration  
**Estimated Time**: 10–14 days  
**Depends On**: Phases 1–3  
**Blocks**: Phases 5–8 (core logic that others extend)  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_4_LANGGRAPH.md](PHASE_4_LANGGRAPH.md)**

**Key Deliverables**:
- [ ] `SwarmState` data class defined
- [ ] `DynamicDiversificationNode` spawns Prospector agents
- [ ] `ProspectorSwarmNode` placeholder for phase 5 integration
- [ ] `OrchestratorNode` consolidates findings
- [ ] `DevilsAdvocateNode` spawns Skeptic agents
- [ ] `VerificationDecisionNode` routes based on score
- [ ] `VerifyNode`, `HumanReviewNode`, `RetryResearchNode` implemented
- [ ] Full StateGraph with edges and conditional routing
- [ ] Unit tests for each node in isolation
- [ ] Integration tests for happy-path execution

---

### **PHASE 5: VIRTUAL THREADS & CONCURRENCY LAYER**
**Objective**: Parallel agent execution using Java 21 Virtual Threads  
**Estimated Time**: 5–7 days  
**Depends On**: Phases 1–4  
**Can Parallelize With**: Phase 6 (after phase 4 spike)  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_5_VIRTUAL_THREADS.md](PHASE_5_VIRTUAL_THREADS.md)**

**Key Deliverables**:
- [ ] `VirtualThreadExecutorFactory` with unbounded virtual thread pool
- [ ] `ParallelAgentExecutor` runs agents concurrently
- [ ] `LLMProvider` interface (abstraction for LLM calls)
- [ ] `OpenAILLMProvider` implementation with retries
- [ ] Timeout handling (30s per agent, continue on failure)
- [ ] ProspectorSwarmNode integrated with parallel execution
- [ ] Monitoring/metrics for active threads
- [ ] Concurrency tests (happy path, timeout, error)

---

### **PHASE 6: WEBFLUX REAL-TIME EVENT STREAMING (SSE)**
**Objective**: Spring WebFlux endpoints for live agent status via Server-Sent Events  
**Estimated Time**: 5–7 days  
**Depends On**: Phases 1–4  
**Can Parallelize With**: Phase 5 (after phase 4 spike)  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_6_WEBFLUX.md](PHASE_6_WEBFLUX.md)**

**Key Deliverables**:
- [ ] `SwarmEvent` data class (eventType, timestamp, data)
- [ ] `SwarmEventBus` pub-sub for in-memory event routing
- [ ] `SwarmController` with REST endpoints
  - [ ] `POST /api/swarm/start-research` — start research
  - [ ] `GET /api/swarm/{queryId}/events` — SSE stream
  - [ ] `GET /api/swarm/{queryId}/human-review` — retrieve HITL state
  - [ ] `POST /api/swarm/{queryId}/human-review` — submit review decision
- [ ] Event emission integrated into SwarmOrchestrator nodes
- [ ] HITL resume logic using LangGraph4j `interrupt_before`
- [ ] Controller tests with SSE stream verification

---

### **PHASE 7: CHAT-STYLE DASHBOARD UI**
**Objective**: Real-time frontend dashboard with agent status + logs + human review  
**Estimated Time**: 5–7 days  
**Depends On**: Phases 1–6 (API endpoints must be ready)  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_7_UI_DASHBOARD.md](PHASE_7_UI_DASHBOARD.md)**

**Key Deliverables**:
- [ ] `src/main/resources/static/index.html` — main dashboard
- [ ] `src/main/resources/static/styles.css` — styling
- [ ] `src/main/resources/static/app.js` — EventSource + DOM logic
- [ ] Query input form
- [ ] Agent status panel (real-time updates)
- [ ] Real-time log (chat-like)
- [ ] Human review modal (HITL)
- [ ] Browser manual testing done

---

### **PHASE 8: INTEGRATION TESTING & DEPLOYMENT**
**Objective**: E2E tests, packaging, Docker, deployment docs  
**Estimated Time**: 5–7 days  
**Depends On**: All phases (integration of full system)  
**Status**: ⬜ NOT STARTED

👉 **[→ PHASE_8_TESTING.md](PHASE_8_TESTING.md)**

**Key Deliverables**:
- [ ] `SwarmIntegrationTest` with Testcontainers
- [ ] E2E flow tested (research → findings → adversarial → human review)
- [ ] Performance tests (10+ concurrent queries)
- [ ] Error recovery tests
- [ ] Fat JAR builds successfully
- [ ] Docker image builds and runs
- [ ] Deployment documentation
- [ ] Spring Boot Actuator health + metrics endpoints

---

## 📊 EXECUTION TIMELINE & DEPENDENCIES

```
PHASE 1 (Bootstrap)  ──────────┐
                                │
PHASE 2 (Neo4j Schema) ◄────────┘
        │
        ├──→ PHASE 3 (Prompts)    (2–3 days, parallel or sequential)
        │         │
        │         └──→ PHASE 4 (StateGraph) ◄──┐
        │                    │                  │
        └────────────────────┤                  │
                             ├────→ PHASE 5 (VirtualThreads) ┐
                             │                               ├──→ PHASE 7 (UI)
                             ├────→ PHASE 6 (WebFlux) ───────┘
                             │
                             └────→ PHASE 8 (Testing & Deployment)

CRITICAL PATH:
Phases 1 → 2 → 4 → {5,6} → 7 → 8

FAST TRACK (with parallelization):
Phases 1 → 2 → 3+4 (overlap) → 5+6 (parallel) → 7 → 8
---

## 🔗 REFERENCE DOCUMENTS

### **Reference: Project Architecture & Dependencies**
👉 **[→ DEPENDENCIES_AND_ARCHITECTURE.md](DEPENDENCIES_AND_ARCHITECTURE.md)**

- Detailed dependency diagram
- Phase parallelism analysis
- Critical path identification

### **Reference: Project Overview (Detailed)**
👉 **[→ PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md)**

- Complete system architecture
- Agent role definitions
- Neo4j schema diagram
- StateGraph flow diagram

### **Reference: Appendices & Code Examples**
👉 **[→ APPENDICES.md](APPENDICES.md)**

- Neo4j query examples
- System prompt examples
- `application.yml` template
- Dockerfile scaffold
- Environment variable reference

---


---

## 🤖 FOR CODING AGENTS

**Recommended Workflow**:

1. **Read this file** (you're here)
2. **Review [PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md)** for full context
3. **Review [DEPENDENCIES_AND_ARCHITECTURE.md](DEPENDENCIES_AND_ARCHITECTURE.md)** to understand critical path
4. **Start with [PHASE_1_BOOTSTRAP.md](PHASE_1_BOOTSTRAP.md)**
5. Follow each phase sequentially, using the **Checklist** and **Verification Steps**
6. If a phase is incomplete, move to the next and note blockers in session memory

**Key Principles**:
- ✅ **Phases are self-contained**: Each file has all context needed (copies of relevant sections)
- ✅ **Checklists are cumulative**: Don't skip items; they build on each other
- ✅ **Code scaffolds are provided**: Use them as starting points, not finished code
- ✅ **Verification steps are mandatory**: Always run them before moving to the next phase

---

## 🚨 COMMON BLOCKERS & SOLUTIONS

| Blocker | Solution |
|---------|----------|
| "Maven dependency not found" | Ensure `pom.xml` has correct repo URLs; try `mvn clean install -U` (update snapshots) |
| "Neo4j connection fails" | Verify Neo4j is running; check `application.yml` URI, user, password |
| "LangGraph4j API unclear" | Refer to LangGraph4j docs; use code scaffolds as templates |
| "Virtual threads not working" | Ensure Java 21; check executor creation in Phase 5 |
| "SSE events not streaming" | Verify `SwarmEventBus` is injected; check browser console for CORS errors |
| "UI not connecting to API" | Check `http://localhost:8080` loads; verify `/api/swarm/events` endpoint exists |

---
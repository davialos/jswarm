# DEPENDENCIES & ARCHITECTURE: EXECUTION STRATEGY

**Purpose**: Detailed dependency analysis for coding agents  
**Audience**: Developers planning parallelization  

---

## 📊 PHASE DEPENDENCY DIAGRAM

```
┌─ PHASE 1: BOOTSTRAP ─────────────────────────────┐
│ Maven project init, Java 21, Spring Boot, Neo4j  │
└────────────────────────┬────────────────────────┘
                         │
      ┌──────────────────┴──────────────────┐
      │                                      │
      ▼                                      ▼
PHASE 2: NEO4J SCHEMA              PHASE 3: AGENT ROLES
(Graph Design)                     (System Prompts)
      │                                      │
      └──────────────────┬───────────────────┘
                         │
                         ▼
          PHASE 4: LANGGRAPH CORE
    (StateGraph, Node Functions)
           │
           ├─────────────────────────────┐
           │                             │
           ▼ (After 4 spike)             ▼ (After 4 spike)
    PHASE 5: VIRTUAL THREADS    PHASE 6: WEBFLUX
    (Parallel Execution)        (Real-time Events)
           │                             │
           └──────────┬──────────────────┘
                      │
                      ▼
            PHASE 7: UI DASHBOARD
            (Chat-style Frontend)
                      │
                      ▼
      PHASE 8: TESTING & DEPLOYMENT
      (E2E Tests, Packaging, Docker)
```

---

## 🔗 DETAILED DEPENDENCY TABLE

| Phase | Depends On | Blocks | Can Parallelize With | Estimated Days |
|-------|-----------|--------|---------------------|-----------------|
| **1: Bootstrap** | None | All | None | 3–5 |
| **2: Neo4j Schema** | Phase 1 | 3–8 | None | 5–7 |
| **3: Agent Roles** | Phase 1 | Phase 4 | Phase 2 (independent) | 2–3 |
| **4: LangGraph** | Phases 1–3 | 5–8 | None (core spike) | 10–14 |
| **5: VirtualThreads** | Phases 1–4 | Phase 7 | Phase 6 (after Phase 4) | 5–7 |
| **6: WebFlux** | Phases 1–4 | Phase 7 | Phase 5 (after Phase 4) | 5–7 |
| **7: UI Dashboard** | Phases 1–6 | Phase 8 | None | 5–7 |
| **8: Testing** | Phases 1–7 | None | None | 5–7 |

---

## ⚡ CRITICAL PATH ANALYSIS

**Critical Path** = Longest sequential chain of dependencies

```
PHASE 1 (3–5 days)
    ↓
PHASE 2 (5–7 days)
    ↓
PHASE 4 (10–14 days) ← CRITICAL: This is the bottleneck
    ↓
PHASE 5 or 6 (5–7 days each, run in parallel)
    ↓
PHASE 7 (5–7 days)
    ↓
PHASE 8 (5–7 days)

MINIMUM SOLO TIME (Critical Path Only):
3–5 + 5–7 + 10–14 + 5–7 + 5–7 + 5–7 = 38–47 days ≈ 6–7 weeks
```

**Optimization**: Parallelize Phases 5 & 6 after Phase 4 spike
- Spike Phase 4 core logic (2–3 days) to understand state graph
- Then start Phase 5 and 6 simultaneously (saves ~5–7 days)
- **Best case: 6 weeks solo**

---

## 🎯 SOLO DEVELOPER EXECUTION PLAN

**Assumption**: 4–6 hours/day development time

### **WEEK 1–2: Infrastructure (Phases 1–2)**
```
Mon–Wed (Week 1): PHASE 1 - Bootstrap
├─ Monday: Maven setup, pom.xml, folder structure
├─ Tuesday: application.yml, Spring Boot entry point
└─ Wednesday: Local Neo4j running, test connection

Thu–Fri (Week 1) + Mon–Wed (Week 2): PHASE 2 - Neo4j Schema
├─ Thursday: Neo4j schema design (Cypher)
├─ Friday: Neo4jContextStore CRUD methods, initial tests
└─ Mon–Wed: GraphRAG lookup, complex queries, integration tests

Status: ✅ Infrastructure ready, database online
```

### **WEEK 2.5–3: Prompts & Graph Orchestration Start (Phase 3 + Phase 4 Spike)**
```
Thu–Fri (Week 2) + Mon (Week 3): PHASE 3 - Agent Roles
├─ Thursday: 4 system prompt files (txt)
├─ Friday: PromptLoader, AgentPromptProvider
└─ Monday: Testing + refinement

Mon–Wed (Week 3): PHASE 4 - LangGraph SPIKE
├─ Monday: SwarmState, DynamicDiversificationNode, routing structure
├─ Tuesday: Understand state graph flow (no parallelization yet)
└─ Wednesday: Basic integration test (single agent, mock LLM)

Status: ✅ Core graph structure understood, ready for parallelization
```

### **WEEK 3.5–5: Concurrency & WebFlux (Phases 5 & 6 in Parallel)**
```
Thu–Fri (Week 3) + Mon–Wed (Week 4) + Thu–Fri (Week 4):
PHASE 5 - Virtual Threads (PARALLEL with Phase 6)
├─ Thu (Week 3): VirtualThreadExecutorFactory, LLMProvider interface
├─ Fri + Mon–Wed (Week 4): ParallelAgentExecutor, timeout handling
├─ Thu (Week 4): Integration with ProspectorSwarmNode
└─ Fri: Concurrency tests

PHASE 6 - WebFlux (PARALLEL with Phase 5)
├─ Thu (Week 3): SwarmEventBus design
├─ Fri + Mon–Wed (Week 4): SwarmController endpoints (SSE, HITL)
├─ Thu (Week 4): Event emission in orchestrator
└─ Fri: Controller tests

Status: ✅ Parallel execution running, real-time streaming working
```

### **WEEK 5.5–6: Frontend & Refinement (Phase 7)**
```
Mon–Wed (Week 5.5): PHASE 7 - UI Dashboard
├─ Monday: HTML structure, CSS styling
├─ Tuesday: JavaScript EventSource client, DOM updates
└─ Wednesday: Human review modal, manual testing

Thu–Fri: Bug fixes + integration debugging
```

### **WEEK 6–7: Testing & Deployment (Phase 8)**
```
Mon–Wed (Week 7): PHASE 8 - Testing & Deployment
├─ Monday: End-to-end tests (Testcontainers)
├─ Tuesday: Performance tests, error recovery
└─ Wednesday: Docker build, deployment docs

Thu–Fri: Final integration test, demo, documentation
```

**Total: 7 weeks (with parallelization)**

---

## 👥 TEAM EXECUTION PLAN (Multiple Developers)

If you have 2–3 developers:

```
TEAM A (Backend Infrastructure):
├─ PHASE 1: Bootstrap (1 dev)
├─ PHASE 2: Neo4j Schema (1 dev)
└─ PHASE 4: LangGraph Orchestration (2 devs)

TEAM B (Concurrency & Streaming):
├─ PHASE 5: Virtual Threads (1 dev)
└─ PHASE 6: WebFlux SSE (1 dev)

TEAM C (Frontend):
└─ PHASE 7: UI Dashboard (1–2 devs)

TEAM D (QA):
├─ PHASE 3: Agent Roles (lightweight, can be done by any team)
└─ PHASE 8: Testing & Deployment (dedicated)

Parallelization allows 4–5 week total (vs. 7 weeks solo)
```

---

## 🚨 RISK ANALYSIS & MITIGATION

| Risk | Probability | Impact | Mitigation |
|------|-------------|--------|-----------|
| **LLM API rate limits** | Medium | High | Implement retry with backoff; use test LLM in Phase 1–4 |
| **Neo4j query performance** | Low | High | Profile queries early; add indexes per schema |
| **Virtual Threads complexity** | Low | Medium | Start with sequential, add virtual threads in Phase 5 |
| **WebFlux SSE connection instability** | Medium | Medium | Implement reconnect logic in browser; test with Chaos Monkey |
| **LangGraph4j API unfamiliarity** | High | High | Spike Phase 4 before parallelizing; use code scaffolds |
| **UI EventSource CORS errors** | Medium | Low | Test CORS early; add Spring @CrossOrigin annotations |

**Mitigation Strategy**:
- ✅ **Phase 1**: Use mock LLM responses (don't call real API yet)
- ✅ **Phase 4**: Spike with Postman-like testing before integration
- ✅ **Phase 5**: Start with sequential execution, profile, then virtualize
- ✅ **Phase 6**: Test SSE with curl before frontend integration

---

## 📋 BLOCKERS & DEPENDENCIES CHECKLIST

### **Before Starting Phase X:**

**Phase 1 START**
- [ ] Java 21 JDK installed
- [ ] Maven 3.8+ installed
- [ ] Git initialized

**Phase 2 START**
- [ ] ✅ Phase 1 complete
- [ ] Local Neo4j running
- [ ] Neo4j driver working (test connection)

**Phase 3 START**
- [ ] ✅ Phase 1 complete
- [ ] Project structure ready (src/main/resources/prompts/)

**Phase 4 START**
- [ ] ✅ Phases 1–3 complete
- [ ] Neo4j schema loaded
- [ ] PromptLoader tested

**Phase 5 START**
- [ ] ✅ Phase 4 complete (at least core state graph)
- [ ] LLM API key obtained
- [ ] Test LLM call working

**Phase 6 START**
- [ ] ✅ Phase 4 complete (core orchestration)
- [ ] SwarmState serializable to JSON
- [ ] Browser fetch() API understanding (test in console)

**Phase 7 START**
- [ ] ✅ Phases 1–6 complete
- [ ] API endpoints verified (curl test)
- [ ] EventSource working in browser console

**Phase 8 START**
- [ ] ✅ All phases 1–7 complete
- [ ] Application runs without errors
- [ ] Manual E2E test successful

---

## 🔧 DEPENDENCY INJECTION ARCHITECTURE

To ensure loose coupling between phases, use Spring's DI pattern:

```java
// Phase 1: Define interfaces, implement basics
@Service
public interface Neo4jContextStore { ... }

// Phase 2: Implement
@Service
public class Neo4jContextStoreImpl implements Neo4jContextStore { ... }

// Phase 4: Inject into orchestrator
@Service
public class SwarmOrchestrator {
    private final Neo4jContextStore contextStore;
    // constructor injection
}

// Phase 5: Inject LLMProvider
@Service
public class ParallelAgentExecutor {
    private final LLMProvider llmProvider;
    // constructor injection
}

// Phase 6: Inject orchestrator + event bus
@RestController
public class SwarmController {
    private final SwarmOrchestrator orchestrator;
    private final SwarmEventBus eventBus;
    // constructor injection
}
```

**Benefit**: Mock implementations for testing; easy to swap components.

---

## 📦 PACKAGE STRUCTURE (By Phase)

```
src/main/java/com/swarmresearch/
│
├── SwarmApplication.java .............. Phase 1
│
├── infrastructure/
│   ├── Neo4jContextStore.java ......... Phase 2
│   ├── Neo4jContextStoreImpl.java ...... Phase 2
│   └── config/Neo4jConfig.java ........ Phase 1
│
├── domain/
│   ├── context/ ........................ Phase 2
│   │   ├── QueryContext.java
│   │   ├── ResearchCycleContext.java
│   │   ├── AgentContext.java
│   │   ├── FindingContext.java
│   │   └── SkepticChallengeContext.java
│   │
│   └── enums/
│       ├── AgentRole.java ............. Phase 3
│       ├── AgentStatus.java ........... Phase 3
│       └── ChallengeType.java ......... Phase 3
│
├── agent/
│   ├── PromptLoader.java .............. Phase 3
│   ├── AgentPromptProvider.java ........ Phase 3
│   └── model/
│       ├── LLMCallResult.java ......... Phase 5
│
├── concurrency/
│   ├── VirtualThreadExecutorFactory.java Phase 5
│   ├── ParallelAgentExecutor.java ..... Phase 5
│   └── model/AgentExecutionContext.java Phase 5
│
├── llm/
│   ├── LLMProvider.java (interface) .. Phase 5
│   ├── OpenAILLMProvider.java ......... Phase 5
│   └── MockLLMProvider.java ........... Phase 5 (testing)
│
├── orchestration/
│   ├── SwarmState.java ................ Phase 4
│   ├── SwarmOrchestrator.java ......... Phase 4
│   ├── node/ ........................... Phase 4
│   │   ├── DynamicDiversificationNode.java
│   │   ├── ProspectorSwarmNode.java
│   │   ├── OrchestratorNode.java
│   │   ├── DevilsAdvocateNode.java
│   │   ├── VerificationDecisionNode.java
│   │   ├── VerifyNode.java
│   │   ├── HumanReviewNode.java
│   │   └── RetryResearchNode.java
│   └── router/ ......................... Phase 4
│       └── EdgeRouter.java
│
├── streaming/
│   ├── SwarmEvent.java ................ Phase 6
│   ├── SwarmEventBus.java ............. Phase 6
│   └── model/
│       ├── EventType.java ............. Phase 6
│       └── HumanReviewState.java ...... Phase 6
│
├── api/
│   ├── SwarmController.java ........... Phase 6
│   ├── model/ .......................... Phase 6
│   │   ├── StartResearchRequest.java
│   │   ├── HumanReviewDecision.java
│   │   └── HumanReviewResponse.java
│
└── util/
    ├── JsonUtils.java
    └── Neo4jQueryBuilder.java

src/main/resources/
├── application.yml ..................... Phase 1
├── prompts/ ............................ Phase 3
│   ├── prospector-academic.txt
│   ├── prospector-social.txt
│   ├── prospector-technical.txt
│   └── skeptic-logical.txt
│
├── neo4j-schema.cypher ................. Phase 2
│
└── static/ ............................. Phase 7
    ├── index.html
    ├── styles.css
    └── app.js
```

---

## ✅ NEXT STEPS

1. **Review this dependency analysis**
2. **Choose execution path**: Solo (6–8 weeks) or Team (4–5 weeks)
3. **Identify your critical path**: Phases 1 → 2 → 4 → {5,6} → 7 → 8
4. **Parallelize where possible**: Phases 5 & 6 can run simultaneously after Phase 4 spike
5. **Proceed to [PHASE_1_BOOTSTRAP.md](PHASE_1_BOOTSTRAP.md)**

---

**Document Version**: 1.0  
**Status**: ✅ Ready for implementation planning

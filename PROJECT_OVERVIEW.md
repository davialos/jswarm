# PROJECT OVERVIEW: SWARM-OF-SWARMS DEEP RESEARCH WORKFLOW

**Date**: May 6, 2026  
**Status**: Architecture & Design Phase Complete  
**Team**: Solo Developer (6–8 week implementation)

---

## 🎯 VISION

Build an intelligent research system that overcomes AI hallucinations and single-perspective bias by:

1. **Spawning multiple specialized agents** (Prospectors) who gather research from different angles (academic, social, technical)
2. **Consolidating findings** into a unified draft via an Orchestrator
3. **Adversarially verifying** the draft using a "Devil's Advocate" swarm that hunts for hallucinations, inconsistencies, and missing citations
4. **Routing failures to humans** for expert judgment (Human-in-the-Loop)

**Result**: High-confidence, 3D-researched answers backed by diverse evidence and human verification.

---

## 🏗️ SYSTEM ARCHITECTURE

```
┌─────────────────────────────────────────────────────────────┐
│                        User Query                           │
│                   "AI Safety Risks"                         │
└──────────────────────┬──────────────────────────────────────┘
                       │
        ┌──────────────▼──────────────┐
        │ DynamicDiversification Node │
        │ (LangGraph4j Entry Point)   │
        └──────────────┬──────────────┘
                       │
    ┌──────────────────┼──────────────────┐
    │                  │                  │
    ▼                  ▼                  ▼
┌─────────────────────────────────────────────────────┐
│     PROSPECTOR SWARM (Virtual Threads)              │
│  Runs in parallel across 3–4 diverse roles:        │
│                                                     │
│  • Prospector-Academic (search peer reviews)       │
│  • Prospector-Social (gather sentiment)            │
│  • Prospector-Technical (deep tech specs)          │
│  • [Prospector-Media] (optional: news/reports)    │
│                                                     │
│  Each agent calls LLM with specialized prompt      │
│  Results → Findings (stored in Neo4j)              │
└──────────────────┬────────────────────────────────┘
                   │
        ┌──────────▼──────────┐
        │  Orchestrator Node  │
        │ (Consolidate Draft) │
        └──────────┬──────────┘
                   │
        ┌──────────▼──────────────┐
        │ DevilsAdvocate Node     │
        │ (Spawn Skeptic Agents)  │
        └──────────┬──────────────┘
                   │
    ┌──────────────┴──────────────┐
    │                             │
    ▼                             ▼
Skeptic-Logical            Skeptic-[other]
(Find issues)              (Custom verification)
    │                             │
    └──────────────┬──────────────┘
                   │
        ┌──────────▼────────────────┐
        │ VerificationDecision Node │
        │ Score > 0.8 → PASS        │
        │ Score < 0.8 → HITL        │
        └──────────┬────────────────┘
                   │
        ┌──────────┴──────────┐
        │                     │
        ▼                     ▼
    ✅ Verify Node      🔴 HumanReview Node
    (Create VerifiedFacts)  (Pause & Wait)
        │                     │
        └──────────┬──────────┘
                   │
        ┌──────────▼──────────┐
        │    Output: Report   │
        │ (VerifiedFacts)     │
        └─────────────────────┘
```

---

## 🧠 AGENT ROLES

### **Prospector Agents** (Diverse Data Gathering)

| Role | Search Focus | Output Format | Purpose |
|------|--------------|---------------|---------|
| **Prospector-Academic** | Peer-reviewed papers, studies, citations | JSON with title, DOI, key points | Academic credibility |
| **Prospector-Social** | News, social media, public sentiment, reports | JSON with sentiment, source URLs, quotes | Real-world perspective |
| **Prospector-Technical** | Documentation, specs, code repos, technical blogs | JSON with technical details, architecture, links | Implementation reality |

### **Skeptic Agents** (Adversarial Verification)

| Role | Challenge Type | Severity Scale | Output Format |
|------|----------------|-----------------|---------------|
| **Skeptic-Logical** | Hallucinations, inconsistencies, missing citations, overclaims | 1–5 (5=critical) | JSON with challenges, recommendations |

### **Orchestrator** (Consolidation)
- Ingests all Prospector findings
- Creates unified narrative
- Links evidence across sources
- Scores confidence per claim

### **Human Reviewer** (HITL Gate)
- Reviews failed adversarial checks
- Decides: APPROVE, RETRY, or REJECT
- Provides context for next iteration

---

## 🗄️ NEO4J KNOWLEDGE GRAPH SCHEMA

### **Node Types**

```
Query
├─ id: UUID
├─ text: String (user query)
├─ createdAt: DateTime
└─ status: ACTIVE | COMPLETE | FAILED

ResearchCycle
├─ id: UUID
├─ cycleNumber: Int
├─ status: IN_PROGRESS | COMPLETE | FAILED
├─ startedAt: DateTime
└─ completedAt: DateTime

Agent
├─ id: UUID
├─ name: String (e.g., "Prospector-Academic-001")
├─ role: PROSPECTOR | SKEPTIC | ORCHESTRATOR
├─ status: PENDING | ACTIVE | COMPLETE | FAILED | TIMEOUT
└─ cycleId: reference to ResearchCycle

Finding
├─ id: UUID
├─ type: ENTITY | FACT | REFERENCE | OPINION
├─ content: String (the finding text)
├─ source: URL or identifier
├─ confidence: Float (0–1)
├─ createdAt: DateTime
└─ agentId: reference to Agent

SkepticChallenge
├─ id: UUID
├─ type: HALLUCINATION | INCONSISTENCY | MISSING_CITATION | OVERCLAIM | BIAS
├─ content: String (the critique)
├─ severity: Int (1–5)
└─ skepticAgentId: reference to Skeptic Agent

VerifiedFact
├─ id: UUID
├─ content: String
├─ evidence: [Finding IDs] (array of supporting findings)
├─ verifiedAt: DateTime
├─ confidence: Float
└─ reviewerNotes: String (human context, optional)
```

### **Relationships**

```
Query -[SPAWNS]-> ResearchCycle
ResearchCycle -[INCLUDES]-> Agent
Agent -[DISCOVERS]-> Finding
Finding -[CHALLENGED_BY]-> SkepticChallenge
Finding -[VERIFIED_AS]-> VerifiedFact
Finding -[LINKS_TO]-> Finding (entity linking across cycles, GraphRAG)
VerifiedFact -[ENRICHED_BY]-> VerifiedFact (long-term knowledge linking)
```

### **Indexes** (Performance)
```cypher
CREATE INDEX ON :Agent(cycleId);
CREATE INDEX ON :Finding(agentId);
CREATE INDEX ON :Finding(type);
CREATE INDEX ON :Finding(confidence);
```

---

## 🔄 LANGGRAPH4J STATE GRAPH FLOW

### **State Schema**

```java
SwarmState {
    // Input
    String queryId;                        // Pointer to Query in Neo4j
    String userQuery;                      // Actual query text
    
    // Process
    String currentCycleId;                 // Pointer to ResearchCycle
    List<String> agentIds;                 // Agent IDs in current cycle
    List<String> findingIds;               // All findings so far
    
    // Status
    String orchestrationStatus;            // PROSPECTORS_ACTIVE, ORCHESTRATING, ADVERSARIAL_REVIEW, COMPLETE
    Map<String, AgentStatus> agentStatuses;// Real-time status per agent
    
    // Verification
    List<String> challengedFindingIds;     // Findings flagged by skeptics
    Double adversarialScore;               // 0–1, pass threshold = 0.8
    String humanReviewTaskId;              // For HITL pause
    
    // Output
    List<String> verifiedFactIds;          // Final verified fact IDs
}
```

### **Node Transitions**

```
START
  ↓
DynamicDiversificationNode
  ├─ Create ResearchCycle
  ├─ Spawn 3–4 Agent nodes (Prospector roles)
  ├─ Update agentIds, agentStatuses = PENDING
  └─ status → PROSPECTORS_ACTIVE
  ↓
ProspectorSwarmNode (Virtual Threads)
  ├─ For each Agent: call LLM with specialized prompt
  ├─ Parse findings, create Finding nodes in Neo4j
  ├─ Update agentStatuses = COMPLETE / FAILED / TIMEOUT
  └─ Populate findingIds
  ↓
OrchestratorNode
  ├─ Query all Findings for cycle
  ├─ Call LLM to synthesize into draft narrative
  └─ status → ORCHESTRATING
  ↓
DevilsAdvocateNode
  ├─ Spawn Skeptic Agents (Neo4j nodes)
  ├─ Call Skeptic-Logical LLM with draft
  ├─ Parse challenges, create SkepticChallenge nodes
  ├─ Calculate adversarialScore = (challenges found / findings) / severity
  └─ status → ADVERSARIAL_REVIEW
  ↓
VerificationDecisionNode (Conditional)
  ├─ if adversarialScore > 0.8 → route to VerifyNode
  ├─ if adversarialScore < 0.6 → route to RetryResearchNode
  └─ else → route to HumanReviewNode (0.6–0.8)
  ↓
[PASS PATH] ✅ VerifyNode
  ├─ Create VerifiedFact nodes in Neo4j
  ├─ Link to evidence Finding IDs
  ├─ Update status = COMPLETE
  └─ END
  
[FAIL PATH] 🔴 HumanReviewNode
  ├─ Use LangGraph4j interrupt_before to pause
  ├─ UI receives signal, displays review form
  ├─ Human submits decision (APPROVE / RETRY / REJECT)
  ├─ Resume from this node
  └─ route based on decision
  
[RETRY PATH] 🔄 RetryResearchNode
  ├─ Increment cycleNumber
  ├─ Pass skeptic feedback to Prospectors
  └─ Loop back to ProspectorSwarmNode
```

---

## ⚡ CONCURRENCY & PERFORMANCE

### **Virtual Threads (Project Loom)**

Why Virtual Threads?
- **Traditional threads**: 1 OS thread per agent = ~1MB memory per thread → 50 agents = 50MB + thread scheduler overhead
- **Virtual threads**: 1000s of lightweight tasks on few OS threads = ~100KB per task → 50 agents = 5MB + negligible overhead

**Implementation**:
```java
ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
// Spawn 3 Prospector agents concurrently
List<Future<FindingContext>> futures = agents.stream()
    .map(agent -> executor.submit(() -> runProspectorAgent(agent)))
    .collect(toList());
```

### **Parallel vs. Sequential**

| Operation | Strategy | Reason |
|-----------|----------|--------|
| **Prospector agents** | Parallel (Virtual Threads) | Different research angles, 30s per agent, total ~35s |
| **Skeptic agents** | Sequential or Parallel | Single skeptic is fast; parallelizing gains minimal |
| **Neo4j operations** | Sequential | Single graph database; batching > parallelizing |

---

## 📡 WEBFLUX STREAMING ARCHITECTURE

### **Event Bus Pattern**

```
SwarmOrchestrator (node functions)
    ↓ (emit events)
SwarmEventBus (pub-sub, Sinks.multicast)
    ↓ (route by queryId)
WebFlux Controller (SSE endpoint)
    ↓ (stream events as text/event-stream)
Browser (EventSource API)
    ↓
UI (update in real-time)
```

### **Event Types**

```
AGENT_STARTED          → {"agentId": "...", "role": "PROSPECTOR_ACADEMIC"}
AGENT_COMPLETED        → {"agentId": "...", "findingsCount": 5}
FINDING_DISCOVERED     → {"findingId": "...", "content": "...", "confidence": 0.9}
CYCLE_COMPLETE         → {"cycleId": "...", "totalFindings": 12}
ADVERSARIAL_REVIEW     → {"challenges": [{type, severity}]}
HUMAN_REVIEW_NEEDED    → {"challengedFindingIds": [...], "adversarialScore": 0.65}
RESEARCH_COMPLETE      → {"verifiedFactIds": [...], "status": "SUCCESS"}
ERROR                  → {"message": "...", "code": "LLM_TIMEOUT"}
```

---

## 🎨 UI ARCHITECTURE

### **Chat-Style Dashboard**

```
┌─────────────────────────────────────────────────┐
│  SWARM-OF-SWARMS RESEARCH DASHBOARD            │
├─────────────────────────────────────────────────┤
│ Query: "AI Safety Risks" [Status: IN_PROGRESS]  │
├─────────────────────────────────────────────────┤
│ AGENT STATUS                                    │
│ ┌───────────────────────────────────────────┐  │
│ │ 🟢 Prospector-Academic: ACTIVE            │  │
│ │    └─ 5 findings discovered               │  │
│ │ 🟡 Prospector-Social: GATHERING DATA      │  │
│ │ ⚪ Prospector-Technical: PENDING           │  │
│ │ 🔴 Skeptic-Logical: FAILED (timeout)      │  │
│ └───────────────────────────────────────────┘  │
├─────────────────────────────────────────────────┤
│ REAL-TIME LOG                                   │
│ ┌───────────────────────────────────────────┐  │
│ │ [14:32:00] Prospector-Academic: STARTED   │  │
│ │ [14:32:15] Finding: "2025 AI Safety Paper" │ │
│ │           Confidence: 0.95                 │  │
│ │ [14:32:30] Finding: "Open AI releases..."  │ │
│ │           Source: openai.com               │  │
│ │ [14:35:00] Orchestrator: Draft complete   │  │
│ │ [14:35:15] Skeptic-Logical: Challenge 1   │ │
│ │           Hallucination (Severity: 3)     │  │
│ │ [14:35:30] Review Decision: PENDING        │  │
│ └───────────────────────────────────────────┘  │
├─────────────────────────────────────────────────┤
│ [HUMAN REVIEW REQUIRED]                        │
│ Adversarial Score: 0.65 (below 0.8 threshold)  │
│ Challenged Findings:                           │
│  • Claim: "GPT-4 was trained on 10T tokens"    │
│    Challenge: No citation provided             │
│    Severity: 3/5 (MISSING_CITATION)            │
│ [APPROVE] [RETRY WITH FEEDBACK] [REJECT]      │
└─────────────────────────────────────────────────┘
```

### **Components**

1. **Query Input Form** — Start research
2. **Agent Status Panel** — Real-time grid of agents + status
3. **Real-time Log** — Scrollable list of events (chat-like)
4. **Human Review Modal** — Pause HITL checkpoint
5. **Output Summary** — Final verified facts

---

## 🔐 DESIGN PRINCIPLES

### **1. Lightweight State Pattern**
- LangGraph4j state = pointers to Neo4j nodes (not full data)
- Prevents massive JSON/token overhead
- Graph becomes the source of truth

### **2. Diversity Over Depth**
- 3–4 agents with different prompts = 3D coverage
- Better than 1 agent with huge context
- Each agent specializes in one angle

### **3. Adversarial Verification**
- Skeptic agents hunt for weaknesses
- Not just "fact-checking" but logical consistency checking
- Catches hallucinations, overclaims, missing evidence

### **4. Human-in-the-Loop**
- Not all decisions are binary
- Threshold-based routing (score 0.6–0.8) → human review
- Humans make final call on edge cases

### **5. Observable Execution**
- Every step emits events
- UI sees everything in real-time
- Facilitates debugging + builds trust

---

## 📈 SCALABILITY ROADMAP (Future)

**Phase 1 (Current)**: 3–4 agents, single Neo4j instance, 1 human reviewer  
**Phase 2 (Future)**: 10+ agents, sharded Neo4j, queue-based execution  
**Phase 3 (Future)**: Multi-model LLM orchestration, distributed verification  

---

## 🛠️ KEY TECHNOLOGIES

| Component | Technology | Why |
|-----------|-----------|-----|
| **Orchestration** | LangGraph4j | State machine + graph execution |
| **Concurrency** | Java 21 Virtual Threads | Lightweight, no thread pool exhaustion |
| **Knowledge Store** | Neo4j | Graph for entity linking + relationships |
| **API** | Spring WebFlux | Async, non-blocking, SSE support |
| **Streaming** | Server-Sent Events (SSE) | Real-time push to browser |
| **LLM Calls** | OpenAI API + Google Search | Diverse information sources |
| **Frontend** | Vanilla JS + HTML/CSS | No framework overhead, simple DOM updates |

---

## ✅ SUCCESS CRITERIA

1. ✅ **Accuracy**: Verified facts have >90% accuracy (human review confirms)
2. ✅ **Diversity**: Each query produces findings from 3+ distinct angles
3. ✅ **Performance**: Single query cycles in <5 minutes (end-to-end)
4. ✅ **Observable**: UI shows live status; no "black box" execution
5. ✅ **Human Control**: HITL gate prevents false positives from reaching output
6. ✅ **Scalable**: Can handle 10+ concurrent queries without degradation
7. ✅ **Maintainable**: System prompts in resource files (non-devs can tweak)

---

**Status**: ✅ Architecture Complete  
**Next**: Begin [PHASE_1_BOOTSTRAP.md](PHASE_1_BOOTSTRAP.md)

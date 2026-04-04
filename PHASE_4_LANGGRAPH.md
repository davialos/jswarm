# PHASE 4: LANGGRAPH4J STATE GRAPH ORCHESTRATION

**Objective**: Design core StateGraph; implement nodes for swarm orchestration (this is the system backbone)  
**Estimated Time**: 10–14 days  
**Depends On**: Phases 1–3  
**Blocks**: Phases 5–8  
**Status**: ⬜ NOT STARTED

---

## ⚠️ CRITICAL PHASE

**This phase is the core of the system.** All other phases extend this. Spike the state graph design (2–3 days) before parallelizing other phases.

---

## ✅ CHECKLIST

- [ ] Design `SwarmState` data class (all fields, serialization)
- [ ] Implement `DynamicDiversificationNode` (spawn Prospector agents)
- [ ] Implement `ProspectorSwarmNode` placeholder (core logic deferred to Phase 5)
- [ ] Implement `OrchestratorNode` (consolidate findings)
- [ ] Implement `DevilsAdvocateNode` (spawn Skeptic agents)
- [ ] Implement `VerificationDecisionNode` (conditional routing)
- [ ] Implement `VerifyNode`, `HumanReviewNode`, `RetryResearchNode`
- [ ] Define all edges and conditional routing
- [ ] Create `SwarmOrchestrator` service to build the graph
- [ ] Unit test each node independently
- [ ] Integration test full happy-path execution

---

## 🧠 SWARMSTATE DATA CLASS

**File**: `src/main/java/com/swarmresearch/orchestration/SwarmState.java`

```java
package com.swarmresearch.orchestration;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SwarmState {
    
    // ===== INPUT =====
    @JsonProperty("query_id")
    private String queryId;
    
    @JsonProperty("user_query")
    private String userQuery;
    
    // ===== PROCESS STATE =====
    @JsonProperty("current_cycle_id")
    private String currentCycleId;
    
    @JsonProperty("cycle_number")
    private int cycleNumber;
    
    @JsonProperty("agent_ids")
    private List<String> agentIds = new ArrayList<>();
    
    @JsonProperty("finding_ids")
    private List<String> findingIds = new ArrayList<>();
    
    // ===== ORCHESTRATION STATE =====
    @JsonProperty("orchestration_status")
    private String orchestrationStatus;  // PROSPECTORS_ACTIVE, ORCHESTRATING, ADVERSARIAL_REVIEW, COMPLETE
    
    @JsonProperty("agent_statuses")
    private Map<String, AgentStatus> agentStatuses = new HashMap<>();
    
    @JsonProperty("draft_summary")
    private String draftSummary;  // Consolidated findings
    
    // ===== VERIFICATION STATE =====
    @JsonProperty("challenged_finding_ids")
    private List<String> challengedFindingIds = new ArrayList<>();
    
    @JsonProperty("adversarial_score")
    private Double adversarialScore;  // 0–1, higher = more issues found
    
    @JsonProperty("human_review_task_id")
    private String humanReviewTaskId;
    
    @JsonProperty("human_review_state")
    private HumanReviewState humanReviewState;
    
    // ===== OUTPUT =====
    @JsonProperty("verified_fact_ids")
    private List<String> verifiedFactIds = new ArrayList<>();
    
    // ===== METADATA =====
    @JsonProperty("created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @JsonProperty("last_updated")
    private LocalDateTime lastUpdated = LocalDateTime.now();
    
    // ===== ERROR STATE =====
    @JsonProperty("error_message")
    private String errorMessage;
    
    @JsonProperty("retry_count")
    private int retryCount = 0;
    
    public enum AgentStatus {
        PENDING, ACTIVE, GATHERING_DATA, ANALYZING, COMPLETE, FAILED, TIMEOUT
    }
}

@Data
@NoArgsConstructor
@AllArgsConstructor
class HumanReviewState {
    private List<String> challengedFindingIds;
    private List<Map<String, Object>> challenges;  // Challenge details
    private Double adversarialScore;
    private String reviewerDecision;  // APPROVE, RETRY, REJECT
    private String reviewerNotes;
}
```

---

## 🎭 NODE IMPLEMENTATIONS

### **Node 1: DynamicDiversificationNode**

```java
@Component
public class DynamicDiversificationNode {
    private final Neo4jContextStore contextStore;
    
    public SwarmState execute(SwarmState state) {
        // Create ResearchCycle
        ResearchCycleContext cycle = contextStore.createResearchCycle(state.getQueryId());
        state.setCurrentCycleId(cycle.getId());
        state.setCycleNumber(cycle.getCycleNumber());
        
        // Create 3 Prospector agents
        List<String> agentIds = new ArrayList<>();
        for (AgentRole role : AgentRole.values()) {
            if (role.name().startsWith("PROSPECTOR")) {
                AgentContext agent = contextStore.createAgent(
                    cycle.getId(), 
                    role.getDisplayName() + "-" + UUID.randomUUID().toString().substring(0, 8),
                    role.name()
                );
                agentIds.add(agent.getId());
                state.getAgentStatuses().put(agent.getId(), SwarmState.AgentStatus.PENDING);
            }
        }
        
        state.setAgentIds(agentIds);
        state.setOrchestrationStatus("PROSPECTORS_ACTIVE");
        state.setLastUpdated(LocalDateTime.now());
        
        return state;
    }
}
```

### **Node 2: ProspectorSwarmNode (Placeholder)**

```java
@Component
public class ProspectorSwarmNode {
    // Detailed implementation in PHASE 5
    // For now, placeholder structure:
    
    public SwarmState execute(SwarmState state) {
        // Phase 5: Virtual Threads + LLM calls
        // For now, return state unchanged (will be extended in Phase 5)
        return state;
    }
}
```

### **Node 3: OrchestratorNode**

```java
@Component
public class OrchestratorNode {
    private final Neo4jContextStore contextStore;
    private final LLMProvider llmProvider;
    
    public SwarmState execute(SwarmState state) {
        // Fetch all findings for this cycle
        List<FindingContext> findings = contextStore.getFindingsByCycle(state.getCurrentCycleId());
        
        // Build findings summary
        StringBuilder findingsSummary = new StringBuilder();
        for (FindingContext finding : findings) {
            findingsSummary.append(String.format("[%s] %s (confidence: %.2f)%n", 
                finding.getType(), finding.getContent(), finding.getConfidence()));
        }
        
        // Call LLM to consolidate
        String consolidationPrompt = String.format(
            "Consolidate these research findings into a coherent narrative:%n%s",
            findingsSummary
        );
        
        LLMCallResult result = llmProvider.callLLM(consolidationPrompt, state.getUserQuery(), 30);
        state.setDraftSummary(result.getContent());
        state.setOrchestrationStatus("ORCHESTRATING");
        state.setLastUpdated(LocalDateTime.now());
        
        return state;
    }
}
```

### **Node 4: DevilsAdvocateNode**

```java
@Component
public class DevilsAdvocateNode {
    private final Neo4jContextStore contextStore;
    private final LLMProvider llmProvider;
    private final AgentPromptProvider promptProvider;
    
    public SwarmState execute(SwarmState state) throws IOException {
        // Create Skeptic agent
        AgentContext skepticAgent = contextStore.createAgent(
            state.getCurrentCycleId(),
            "Skeptic-Logical",
            "SKEPTIC_LOGICAL"
        );
        
        // Get skeptic prompt and call LLM
        String skepticPrompt = promptProvider.getSkepticPrompt(
            state.getDraftSummary(),
            state.getFindingIds().toString()
        );
        
        LLMCallResult result = llmProvider.callLLM(skepticPrompt, "", 30);
        
        // Parse result JSON (simplified)
        // TODO: Use Jackson to parse challenges
        
        // Calculate adversarial score (% of findings challenged / severity)
        // Store challenges in Neo4j
        
        state.setOrchestrationStatus("ADVERSARIAL_REVIEW");
        state.setAdversarialScore(0.7);  // Placeholder
        
        return state;
    }
}
```

### **Node 5: VerificationDecisionNode**

```java
@Component
public class VerificationDecisionNode {
    
    public SwarmState execute(SwarmState state) {
        Double score = state.getAdversarialScore();
        
        if (score > 0.8) {
            state.setOrchestrationStatus("PASS");
            return state;  // Route to VerifyNode
        } else if (score < 0.6) {
            state.setOrchestrationStatus("RETRY");
            return state;  // Route to RetryResearchNode
        } else {
            state.setOrchestrationStatus("HUMAN_REVIEW");
            state.setHumanReviewTaskId(UUID.randomUUID().toString());
            return state;  // Route to HumanReviewNode
        }
    }
}
```

### **Node 6-8: Terminal Nodes** (VerifyNode, HumanReviewNode, RetryResearchNode)

```java
@Component
public class VerifyNode {
    private final Neo4jContextStore contextStore;
    
    public SwarmState execute(SwarmState state) {
        // Create VerifiedFact nodes from findings
        for (String findingId : state.getFindingIds()) {
            // contextStore.createVerifiedFact(...)
        }
        
        state.setOrchestrationStatus("COMPLETE");
        return state;
    }
}

@Component
public class HumanReviewNode {
    // Pause execution here; wait for human input via REST endpoint
    // Use LangGraph4j interrupt_before pattern
    public SwarmState execute(SwarmState state) {
        // Emit event for UI
        // Wait for human review
        return state;
    }
}

@Component
public class RetryResearchNode {
    public SwarmState execute(SwarmState state) {
        // Increment cycle counter, reset state for next iteration
        state.setCycleNumber(state.getCycleNumber() + 1);
        state.setRetryCount(state.getRetryCount() + 1);
        
        // Will route back to ProspectorSwarmNode
        return state;
    }
}
```

---

## 🔗 LANGGRAPH STRUCTURE

**File**: `src/main/java/com/swarmresearch/orchestration/SwarmOrchestrator.java`

```java
package com.swarmresearch.orchestration;

import dev.langchain4j.service.AiService;
import org.springframework.stereotype.Service;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SwarmOrchestrator {
    // Inject all nodes
    private final DynamicDiversificationNode diversificationNode;
    private final ProspectorSwarmNode prospectorSwarmNode;
    private final OrchestratorNode orchestratorNode;
    private final DevilsAdvocateNode devilsAdvocateNode;
    private final VerificationDecisionNode verificationDecisionNode;
    private final VerifyNode verifyNode;
    private final HumanReviewNode humanReviewNode;
    private final RetryResearchNode retryResearchNode;
    
    private final Neo4jContextStore contextStore;
    private final SwarmEventBus eventBus;  // (Phase 6)
    
    // StateGraph (simplified representation)
    // In real LangGraph4j, you'd use the StateGraph builder API
    
    public SwarmState executeResearch(String userQuery) throws Exception {
        // 1. Create Query in Neo4j
        QueryContext query = contextStore.createQuery(userQuery);
        
        // 2. Initialize state
        SwarmState state = new SwarmState();
        state.setQueryId(query.getId());
        state.setUserQuery(userQuery);
        
        // 3. Execute nodes in sequence
        state = diversificationNode.execute(state);
        eventBus.emit(SwarmEvent.agentStarted(state.getQueryId(), state.getAgentIds().get(0)));
        
        state = prospectorSwarmNode.execute(state);
        eventBus.emit(SwarmEvent.prospectorComplete(state.getQueryId(), state.getFindingIds().size()));
        
        state = orchestratorNode.execute(state);
        eventBus.emit(SwarmEvent.orchestratorComplete(state.getQueryId()));
        
        state = devilsAdvocateNode.execute(state);
        eventBus.emit(SwarmEvent.adversarialReviewComplete(state.getQueryId(), state.getAdversarialScore()));
        
        // 4. Conditional routing
        state = verificationDecisionNode.execute(state);
        
        if ("PASS".equals(state.getOrchestrationStatus())) {
            state = verifyNode.execute(state);
            eventBus.emit(SwarmEvent.researchComplete(state.getQueryId()));
        } else if ("HUMAN_REVIEW".equals(state.getOrchestrationStatus())) {
            state = humanReviewNode.execute(state);
            eventBus.emit(SwarmEvent.humanReviewNeeded(state.getQueryId(), state.getHumanReviewTaskId()));
            // Wait for interruption / resume
        } else if ("RETRY".equals(state.getOrchestrationStatus())) {
            state = retryResearchNode.execute(state);
            // Loop back to prospectorSwarmNode
            return executeResearch(userQuery);
        }
        
        return state;
    }
}
```

---

## 🧪 UNIT TESTS

```java
@SpringBootTest
@ExtendWith(MockitoExtension.class)
public class SwarmOrchestratorTest {
    
    @InjectMocks
    private SwarmOrchestrator orchestrator;
    
    @Mock
    private Neo4jContextStore contextStore;
    
    @Mock
    private SwarmEventBus eventBus;
    
    @Test
    void testDiversificationNode() {
        // Mock Neo4j responses
        // Execute node
        // Assert state changes
    }
    
    @Test
    void testHappyPathExecution() throws Exception {
        // Setup mocks
        // Execute full workflow
        // Verify nodes called in order
        // Assert final state is COMPLETE
    }
}
```

---

## ✅ VERIFICATION STEPS

1. **Compile without errors**
   ```bash
   mvn clean compile
   ```

2. **Run unit tests**
   ```bash
   mvn test -Dtest=SwarmOrchestratorTest
   ```

3. **Manual integration test**
   ```bash
   mvn spring-boot:run
   # POST http://localhost:8080/api/swarm/start-research
   # { "query": "AI Safety Risks" }
   ```

---

## 🎯 SUCCESS CRITERIA

- [ ] All node classes compile without errors
- [ ] SwarmState serializes to/from JSON
- [ ] Nodes execute in correct order
- [ ] State transitions properly
- [ ] Unit tests passing
- [ ] Neo4j state persists correctly

---

## 🚀 NEXT PHASES

After Phase 4 spike, you can parallelize:
- **[PHASE_5_VIRTUAL_THREADS.md](PHASE_5_VIRTUAL_THREADS.md)** → ProspectorSwarmNode with concurrency
- **[PHASE_6_WEBFLUX.md](PHASE_6_WEBFLUX.md)** → Event streaming + HITL

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________

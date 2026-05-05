# PHASE 6: WEBFLUX REAL-TIME EVENT STREAMING (SSE)

**Objective**: Implement Spring WebFlux endpoints for live agent status via Server-Sent Events  
**Estimated Time**: 5–7 days  
**Depends On**: Phases 1–4  
**Can Parallelize With**: Phase 5  
**Status**: ⬜ NOT STARTED

---

## ✅ CHECKLIST

- [ ] Create `SwarmEvent` data class
- [ ] Create `SwarmEventBus` pub-sub for event routing
- [ ] Create `SwarmController` REST endpoints
  - [ ] `POST /api/swarm/start-research`
  - [ ] `GET /api/swarm/{queryId}/events` (SSE stream)
  - [ ] `GET /api/swarm/{queryId}/human-review`
  - [ ] `POST /api/swarm/{queryId}/human-review`
- [ ] Integrate event emission into orchestrator nodes
- [ ] Implement HITL resume logic
- [ ] Write controller tests

---

## 💻 IMPLEMENTATION

### **SwarmEvent Data Class**

**File**: `src/main/java/com/swarmresearch/streaming/SwarmEvent.java`

```java
package com.swarmresearch.streaming;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SwarmEvent {
    
    @JsonProperty("event_id")
    private String eventId;
    
    @JsonProperty("event_type")
    private String eventType;  // AGENT_STARTED, FINDING_DISCOVERED, HUMAN_REVIEW_NEEDED, etc.
    
    @JsonProperty("timestamp")
    private LocalDateTime timestamp;
    
    @JsonProperty("query_id")
    private String queryId;
    
    @JsonProperty("cycle_id")
    private String cycleId;
    
    @JsonProperty("message")
    private String message;
    
    @JsonProperty("data")
    private Map<String, Object> data;  // Flexible for different event types
    
    // Factory methods
    public static SwarmEvent agentStarted(String queryId, String agentId) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("AGENT_STARTED")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Agent started: " + agentId)
            .data(Map.of("agent_id", agentId))
            .build();
    }
    
    public static SwarmEvent findingDiscovered(String queryId, String findingContent) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("FINDING_DISCOVERED")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Finding: " + findingContent.substring(0, Math.min(100, findingContent.length())))
            .data(Map.of("finding_content", findingContent))
            .build();
    }
    
    public static SwarmEvent humanReviewNeeded(String queryId, String taskId) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("HUMAN_REVIEW_NEEDED")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Human review required")
            .data(Map.of("task_id", taskId))
            .build();
    }
    
    public static SwarmEvent researchComplete(String queryId) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("RESEARCH_COMPLETE")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Research completed successfully")
            .build();
    }
    
    // ... more factory methods
}
```

### **SwarmEventBus (Pub-Sub)**

**File**: `src/main/java/com/swarmresearch/streaming/SwarmEventBus.java`

```java
package com.swarmresearch.streaming;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.core.publisher.Sinks.Multicast;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class SwarmEventBus {
    
    // One sink per queryId
    private final Map<String, Multicast<SwarmEvent>> sinks = new HashMap<>();
    
    public void emit(SwarmEvent event) {
        String queryId = event.getQueryId();
        
        // Create sink if doesn't exist
        if (!sinks.containsKey(queryId)) {
            Multicast<SwarmEvent> sink = Sinks.multicast()
                .onBackpressureBuffer();
            sinks.put(queryId, sink);
            log.info("Created event sink for query: {}", queryId);
        }
        
        // Emit event
        Multicast<SwarmEvent> sink = sinks.get(queryId);
        Sinks.EmitResult result = sink.tryEmitNext(event);
        
        if (result.isFailure()) {
            log.error("Failed to emit event for query {}: {}", queryId, result);
        } else {
            log.debug("Emitted event: {} for query {}", event.getEventType(), queryId);
        }
    }
    
    public Flux<SwarmEvent> subscribe(String queryId) {
        return sinks.computeIfAbsent(queryId, k -> 
            Sinks.multicast().onBackpressureBuffer()
        ).asFlux();
    }
    
    public void complete(String queryId) {
        if (sinks.containsKey(queryId)) {
            sinks.get(queryId).tryEmitComplete();
            log.info("Completed event stream for query: {}", queryId);
        }
    }
}
```

### **SwarmController**

**File**: `src/main/java/com/swarmresearch/api/SwarmController.java`

```java
package com.swarmresearch.api;

import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.Map;
import java.util.UUID;
import com.swarmresearch.orchestration.SwarmOrchestrator;
import com.swarmresearch.streaming.SwarmEvent;
import com.swarmresearch.streaming.SwarmEventBus;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/swarm")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SwarmController {
    
    private final SwarmOrchestrator orchestrator;
    private final SwarmEventBus eventBus;
    private final Neo4jContextStore contextStore;
    
    /**
     * Start a new research cycle
     */
    @PostMapping("/start-research")
    public Mono<Map<String, String>> startResearch(@RequestBody String userQuery) {
        log.info("Starting research for query: {}", userQuery);
        
        return Mono.fromCallable(() -> {
            // Create Query in Neo4j
            var queryContext = contextStore.createQuery(userQuery);
            
            // Start orchestrator in background
            orchestrator.executeResearchAsync(queryContext.getId(), userQuery)
                .subscribe(
                    result -> log.info("Research completed for {}", queryContext.getId()),
                    error -> log.error("Research failed", error)
                );
            
            return Map.of("queryId", queryContext.getId());
        });
    }
    
    /**
     * Stream events as Server-Sent Events
     */
    @GetMapping(value = "/{queryId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<SwarmEvent>> streamEvents(@PathVariable String queryId) {
        log.info("Client subscribed to events for query: {}", queryId);
        
        return eventBus.subscribe(queryId)
            .map(event -> ServerSentEvent.<SwarmEvent>builder()
                .id(event.getEventId())
                .event(event.getEventType())
                .data(event)
                .build())
            .doFinally(signal -> log.info("Event stream closed for query: {}", queryId));
    }
    
    /**
     * Get human review state (findings that failed adversarial check)
     */
    @GetMapping("/{queryId}/human-review")
    public Mono<HumanReviewResponse> getHumanReviewState(@PathVariable String queryId) {
        log.info("Fetching human review state for query: {}", queryId);
        
        return Mono.fromCallable(() -> {
            // Retrieve current SwarmState from Neo4j or memory
            // Build response with challenged findings
            
            return HumanReviewResponse.builder()
                .queryId(queryId)
                .challenges(List.of(
                    Map.of("finding", "...", "challenge", "...", "severity", 3)
                ))
                .adversarialScore(0.65)
                .build();
        });
    }
    
    /**
     * Submit human review decision
     */
    @PostMapping("/{queryId}/human-review")
    public Mono<Void> submitHumanReview(
        @PathVariable String queryId,
        @RequestBody HumanReviewDecision decision) 
    {
        log.info("Human review submitted for {}: {}", queryId, decision.getDecision());
        
        return Mono.fromRunnable(() -> {
            // Resume orchestrator from HumanReviewNode
            // Pass decision to state
            orchestrator.resumeFromHumanReview(queryId, decision)
                .subscribe();
        });
    }
    
    /**
     * Get research results
     */
    @GetMapping("/{queryId}/results")
    public Mono<ResearchResultsResponse> getResults(@PathVariable String queryId) {
        return Mono.fromCallable(() -> {
            // Fetch VerifiedFacts from Neo4j
            // Build response
            return new ResearchResultsResponse();
        });
    }
}

// DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class HumanReviewResponse {
    private String queryId;
    private List<Map<String, Object>> challenges;
    private Double adversarialScore;
}

@Data
@NoArgsConstructor
@AllArgsConstructor
class HumanReviewDecision {
    private String queryId;
    private String decision;  // APPROVE, RETRY, REJECT
    private String notes;
}

@Data
class ResearchResultsResponse {
    private String queryId;
    private List<String> verifiedFacts;
    private int totalFindings;
    private String status;
}
```

### **Event Emission in Orchestrator**

Update SwarmOrchestrator to emit events:

```java
@Service
@RequiredArgsConstructor
public class SwarmOrchestrator {
    // ... inject SwarmEventBus
    
    public Mono<SwarmState> executeResearchAsync(String queryId, String userQuery) {
        return Mono.fromCallable(() -> {
            SwarmState state = new SwarmState();
            state.setQueryId(queryId);
            state.setUserQuery(userQuery);
            
            // Node 1: Diversification
            state = diversificationNode.execute(state);
            eventBus.emit(SwarmEvent.agentStarted(queryId, state.getAgentIds().get(0)));
            
            // Node 2: Prospector swarm
            state = prospectorSwarmNode.execute(state);
            for (String findingId : state.getFindingIds()) {
                eventBus.emit(SwarmEvent.findingDiscovered(queryId, "Finding " + findingId));
            }
            
            // ... more nodes ...
            
            // Final event
            if ("COMPLETE".equals(state.getOrchestrationStatus())) {
                eventBus.emit(SwarmEvent.researchComplete(queryId));
                eventBus.complete(queryId);
            }
            
            return state;
        }).subscribeOn(Schedulers.parallel());
    }
    
    public Mono<Void> resumeFromHumanReview(String queryId, HumanReviewDecision decision) {
        return Mono.fromRunnable(() -> {
            log.info("Resuming from human review: {} - {}", queryId, decision.getDecision());
            // Resume orchestration based on decision
        });
    }
}
```

---

## 🧪 CONTROLLER TESTS

**File**: `src/test/java/com/swarmresearch/api/SwarmControllerTest.java`

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SwarmControllerTest {
    
    @Autowired
    private WebTestClient webTestClient;
    
    @MockBean
    private SwarmOrchestrator orchestrator;
    
    @MockBean
    private Neo4jContextStore contextStore;
    
    @Test
    void testStartResearch() {
        webTestClient.post()
            .uri("/api/swarm/start-research")
            .bodyValue("test query")
            .exchange()
            .expectStatus().isOk()
            .expectJsonPath("$.queryId").isNotEmpty();
    }
    
    @Test
    void testSSEStream() {
        webTestClient.get()
            .uri("/api/swarm/test-query-id/events")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.TEXT_EVENT_STREAM_VALUE);
    }
}
```

---

## ✅ VERIFICATION STEPS

1. **Test SSE endpoint with curl**
   ```bash
   curl -N http://localhost:8080/api/swarm/test-query-id/events
   # Should display: ": heartbeat" every few seconds
   ```

2. **Emit an event**
   ```java
   @Autowired
   private SwarmEventBus eventBus;
   
   eventBus.emit(SwarmEvent.findingDiscovered("test-query-id", "test finding"));
   // Event should appear in curl stream above
   ```

3. **Run controller tests**
   ```bash
   mvn test -Dtest=SwarmControllerTest
   ```

---

## 🎯 SUCCESS CRITERIA

- [ ] POST `/api/swarm/start-research` returns queryId
- [ ] GET `/api/swarm/{queryId}/events` streams ServerSentEvent
- [ ] Events emit in real-time
- [ ] Human review endpoints working
- [ ] Controller tests passing
- [ ] No memory leaks in event streaming

---

## 🚀 NEXT PHASE

Proceed to **[PHASE_7_UI_DASHBOARD.md](PHASE_7_UI_DASHBOARD.md)**

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________

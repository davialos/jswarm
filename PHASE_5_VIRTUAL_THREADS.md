# PHASE 5: VIRTUAL THREADS & CONCURRENCY LAYER

**Objective**: Implement Java 21 Virtual Threads for parallel agent execution  
**Estimated Time**: 5–7 days  
**Depends On**: Phases 1–4  
**Can Parallelize With**: Phase 6  
**Status**: ⬜ NOT STARTED

---

## ✅ CHECKLIST

- [ ] Create `VirtualThreadExecutorFactory`
- [ ] Create `LLMProvider` interface (abstraction for LLM calls)
- [ ] Create `OpenAILLMProvider` implementation
- [ ] Create `ParallelAgentExecutor` for concurrent agent runs
- [ ] Integrate with `ProspectorSwarmNode`
- [ ] Add timeout handling (30s per agent, continue on failure)
- [ ] Add monitoring/metrics
- [ ] Write concurrency tests (happy path, timeout, error)

---

## 💻 IMPLEMENTATION

### **LLMProvider Interface**

**File**: `src/main/java/com/swarmresearch/llm/LLMProvider.java`

```java
package com.swarmresearch.llm;

public interface LLMProvider {
    
    LLMCallResult callLLM(String systemPrompt, String userMessage, int timeoutSeconds);
    
    // Optional: batch calls for efficiency
    List<LLMCallResult> callLLMBatch(List<LLMCall> calls, int timeoutSeconds);
}

@Data
@AllArgsConstructor
class LLMCall {
    String systemPrompt;
    String userMessage;
}

@Data
@AllArgsConstructor
class LLMCallResult {
    String content;
    int tokensUsed;
    long executionTimeMs;
    boolean success;
    String error;
}
```

### **OpenAILLMProvider Implementation**

**File**: `src/main/java/com/swarmresearch/llm/OpenAILLMProvider.java`

```java
package com.swarmresearch.llm;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.*;
import java.net.http.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class OpenAILLMProvider implements LLMProvider {
    
    @Value("${llm.openai.api-key}")
    private String apiKey;
    
    @Value("${llm.openai.model}")
    private String model;
    
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public LLMCallResult callLLM(String systemPrompt, String userMessage, int timeoutSeconds) {
        long startTime = System.currentTimeMillis();
        
        try {
            // Build request
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 2000);
            
            List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userMessage)
            );
            requestBody.put("messages", messages);
            
            String jsonBody = objectMapper.writeValueAsString(requestBody);
            
            // Make HTTP request
            HttpRequest request = HttpRequest.newBuilder()
                .uri(new java.net.URI("https://api.openai.com/v1/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .timeout(java.time.Duration.ofSeconds(timeoutSeconds))
                .build();
            
            HttpResponse<String> response = httpClient.send(request, 
                HttpResponse.BodyHandlers.ofString());
            
            // Parse response
            Map<String, Object> responseMap = objectMapper.readValue(
                response.body(), 
                new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {}
            );
            
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            String content = (String) message.get("content");
            
            Map<String, Object> usage = (Map<String, Object>) responseMap.get("usage");
            int tokensUsed = ((Number) usage.get("total_tokens")).intValue();
            
            long executionTime = System.currentTimeMillis() - startTime;
            
            return new LLMCallResult(content, tokensUsed, executionTime, true, null);
            
        } catch (java.util.concurrent.TimeoutException e) {
            log.error("LLM timeout after {}s", timeoutSeconds);
            return new LLMCallResult(null, 0, System.currentTimeMillis() - startTime, false, 
                "Timeout: " + e.getMessage());
        } catch (Exception e) {
            log.error("LLM call failed", e);
            return new LLMCallResult(null, 0, System.currentTimeMillis() - startTime, false, 
                e.getMessage());
        }
    }
    
    @Override
    public List<LLMCallResult> callLLMBatch(List<LLMCall> calls, int timeoutSeconds) {
        return calls.stream()
            .map(call -> callLLM(call.getSystemPrompt(), call.getUserMessage(), timeoutSeconds))
            .toList();
    }
}
```

### **VirtualThreadExecutorFactory**

**File**: `src/main/java/com/swarmresearch/concurrency/VirtualThreadExecutorFactory.java`

```java
package com.swarmresearch.concurrency;

import java.util.concurrent.*;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class VirtualThreadExecutorFactory {
    
    public ExecutorService createVirtualThreadExecutor() {
        log.info("Creating virtual thread executor (Project Loom)");
        return Executors.newVirtualThreadPerTaskExecutor();
    }
    
    public ExecutorService createBoundedVirtualThreadExecutor(int maxQueueSize) {
        // Bounded executor with backpressure
        return new ThreadPoolExecutor(
            0,  // core threads
            Integer.MAX_VALUE,  // max threads (virtual)
            60, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(maxQueueSize),  // backpressure queue
            Thread.ofVirtual().factory(),
            new ThreadPoolExecutor.AbortPolicy()  // reject if queue full
        );
    }
}
```

### **ParallelAgentExecutor**

**File**: `src/main/java/com/swarmresearch/concurrency/ParallelAgentExecutor.java`

```java
package com.swarmresearch.concurrency;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.*;
import com.swarmresearch.llm.*;
import com.swarmresearch.agent.AgentPromptProvider;
import com.swarmresearch.domain.context.FindingContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParallelAgentExecutor {
    
    private final VirtualThreadExecutorFactory executorFactory;
    private final LLMProvider llmProvider;
    private final AgentPromptProvider promptProvider;
    private final Neo4jContextStore contextStore;
    
    public List<FindingContext> runAgentsInParallel(
        List<String> agentIds,
        AgentRole role,
        Map<String, String> promptVariables) 
    {
        ExecutorService executor = executorFactory.createVirtualThreadExecutor();
        List<Future<FindingContext>> futures = new ArrayList<>();
        
        try {
            // Submit all agents
            for (String agentId : agentIds) {
                futures.add(executor.submit(() -> 
                    runSingleAgent(agentId, role, promptVariables)
                ));
            }
            
            // Collect results with timeout
            List<FindingContext> results = new ArrayList<>();
            for (int i = 0; i < futures.size(); i++) {
                try {
                    FindingContext result = futures.get(i).get(35, TimeUnit.SECONDS);  // 30s LLM + 5s buffer
                    results.add(result);
                    log.info("Agent {} completed", agentIds.get(i));
                } catch (TimeoutException e) {
                    log.warn("Agent {} timeout", agentIds.get(i));
                    results.add(FindingContext.timeout(agentIds.get(i)));
                    futures.get(i).cancel(true);
                }
            }
            
            return results;
            
        } finally {
            executor.shutdown();
        }
    }
    
    private FindingContext runSingleAgent(
        String agentId,
        AgentRole role,
        Map<String, String> promptVariables) 
    {
        try {
            // Get specialized prompt
            String systemPrompt = promptProvider.getSystemPrompt(role, promptVariables);
            String userMessage = promptVariables.getOrDefault("query", "");
            
            // Call LLM
            LLMCallResult llmResult = llmProvider.callLLM(systemPrompt, userMessage, 30);
            
            if (!llmResult.isSuccess()) {
                log.error("Agent {} LLM call failed: {}", agentId, llmResult.getError());
                return FindingContext.error(agentId, llmResult.getError());
            }
            
            // Parse findings from LLM response (JSON)
            // Create Finding nodes in Neo4j
            // TODO: implement JSON parsing + Neo4j writing
            
            return new FindingContext(
                UUID.randomUUID().toString(),
                llmResult.getContent(),
                "FACT",
                "LLM-generated",
                0.85
            );
            
        } catch (Exception e) {
            log.error("Agent {} execution failed", agentId, e);
            return FindingContext.error(agentId, e.getMessage());
        }
    }
}
```

### **Integrate with ProspectorSwarmNode**

Update Phase 4's ProspectorSwarmNode:

```java
@Component
public class ProspectorSwarmNode {
    private final ParallelAgentExecutor parallelExecutor;
    private final Neo4jContextStore contextStore;
    
    public SwarmState execute(SwarmState state) {
        // Prepare prompt variables
        Map<String, String> promptVariables = Map.of(
            "query", state.getUserQuery(),
            "previousFindings", String.join(", ", state.getFindingIds())
        );
        
        // Run Prospector agents in parallel (Virtual Threads)
        List<FindingContext> findings = parallelExecutor.runAgentsInParallel(
            state.getAgentIds(),
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVariables
        );
        
        // Store findings in Neo4j
        for (FindingContext finding : findings) {
            contextStore.createFinding(
                state.getAgentIds().get(0),  // agentId
                finding.getContent(),
                finding.getType(),
                finding.getSource(),
                finding.getConfidence()
            );
        }
        
        state.setFindingIds(findings.stream()
            .map(FindingContext::getId)
            .toList());
        
        return state;
    }
}
```

---

## 🧪 CONCURRENCY TESTS

**File**: `src/test/java/com/swarmresearch/concurrency/ParallelAgentExecutorTest.java`

```java
@SpringBootTest
public class ParallelAgentExecutorTest {
    
    @Autowired
    private ParallelAgentExecutor executor;
    
    @MockBean
    private LLMProvider llmProvider;
    
    @Test
    void testParallelExecution() {
        // Mock LLM responses
        when(llmProvider.callLLM(any(), any(), anyInt()))
            .thenReturn(new LLMCallResult("findings", 100, 1000, true, null));
        
        // Run 3 agents in parallel
        List<String> agentIds = List.of("agent-1", "agent-2", "agent-3");
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            Map.of("query", "test query")
        );
        
        assertEquals(3, results.size());
        assertTrue(results.stream().allMatch(r -> r != null));
    }
    
    @Test
    void testTimeoutHandling() {
        // Mock timeout
        when(llmProvider.callLLM(any(), any(), anyInt()))
            .thenThrow(new TimeoutException());
        
        // Should still complete, with timeout results
        List<FindingContext> results = executor.runAgentsInParallel(
            List.of("agent-1", "agent-2"),
            AgentRole.PROSPECTOR_ACADEMIC,
            Map.of("query", "test")
        );
        
        assertTrue(results.stream().anyMatch(r -> r.isTimeout()));
    }
}
```

---

## ✅ VERIFICATION STEPS

1. **Verify Virtual Threads are used**
   ```bash
   # Check thread count during execution
   jcmd <pid> Thread.print | grep "virtual"
   ```

2. **Run unit tests**
   ```bash
   mvn test -Dtest=ParallelAgentExecutorTest
   ```

3. **Load test with concurrent agents**
   ```java
   @Test
   void testLoadWith50Agents() {
       // Create 50 agents, run in parallel
       // Assert all complete within 40s (30s LLM + overhead)
   }
   ```

---

## 🎯 SUCCESS CRITERIA

- [ ] Virtual thread executor created
- [ ] LLMProvider interface + OpenAI implementation
- [ ] ParallelAgentExecutor runs agents concurrently
- [ ] Timeout handling works (30s per agent)
- [ ] ProspectorSwarmNode integrated
- [ ] Concurrency tests passing
- [ ] No thread pool exhaustion with 50+ agents

---

## 🚀 NEXT PHASE

Proceed to **[PHASE_6_WEBFLUX.md](PHASE_6_WEBFLUX.md)** (can run in parallel)

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________

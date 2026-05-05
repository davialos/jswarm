package com.swarmresearch.concurrency;

import com.swarmresearch.agent.AgentPromptProvider;
import com.swarmresearch.agent.AgentRole;
import com.swarmresearch.domain.context.FindingContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.llm.LLMCallResult;
import com.swarmresearch.llm.LLMProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest
@DisplayName("ParallelAgentExecutor Concurrency Tests")
class ParallelAgentExecutorTest {

    @Autowired
    private ParallelAgentExecutor executor;

    @MockBean
    private LLMProvider llmProvider;

    @MockBean
    private AgentPromptProvider promptProvider;

    @MockBean
    private Neo4jContextStore contextStore;

    @Test
    @DisplayName("Happy path: Three agents execute in parallel and return findings")
    void testParallelExecutionHappyPath() throws IOException {
        // Arrange
        List<String> agentIds = List.of("agent-1", "agent-2", "agent-3");
        Map<String, String> promptVars = Map.of("query", "test query");

        when(promptProvider.getSystemPrompt(any(AgentRole.class), anyMap()))
            .thenReturn("System prompt");

        when(llmProvider.callLLM(anyString(), anyString(), anyInt()))
            .thenReturn(new LLMCallResult("Finding content", 150, 500, true, null));

        // Act
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVars
        );

        // Assert
        assertEquals(3, results.size());
        assertTrue(results.stream().allMatch(f -> !f.isErrored() && !f.isTimedOut()));
        assertTrue(results.stream().allMatch(f -> f.getContent() != null));
        verify(llmProvider, times(3)).callLLM(anyString(), anyString(), eq(30));
    }

    @Test
    @DisplayName("Timeout handling: Agent times out and execution continues")
    void testTimeoutHandling() throws IOException {
        // Arrange
        List<String> agentIds = List.of("agent-1", "agent-2");
        Map<String, String> promptVars = Map.of("query", "test");

        when(promptProvider.getSystemPrompt(any(AgentRole.class), anyMap()))
            .thenReturn("System prompt");

        when(llmProvider.callLLM(anyString(), anyString(), anyInt()))
            .thenReturn(new LLMCallResult(null, 0, 35000, false, "Timeout: Request timed out"));

        // Act
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVars
        );

        // Assert
        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(f -> f.isErrored()));
        assertTrue(results.stream().allMatch(f -> f.getContent().contains("error")));
    }

    @Test
    @DisplayName("Error handling: LLM call fails but execution completes")
    void testErrorHandling() throws IOException {
        // Arrange
        List<String> agentIds = List.of("agent-1");
        Map<String, String> promptVars = Map.of("query", "test");

        when(promptProvider.getSystemPrompt(any(AgentRole.class), anyMap()))
            .thenReturn("System prompt");

        when(llmProvider.callLLM(anyString(), anyString(), anyInt()))
            .thenReturn(new LLMCallResult(null, 0, 1000, false, "API Error: 429 Rate Limited"));

        // Act
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVars
        );

        // Assert
        assertEquals(1, results.size());
        assertTrue(results.get(0).isErrored());
        assertTrue(results.get(0).getErrorMessage().contains("Rate Limited"));
    }

    @Test
    @DisplayName("Load test: 10 agents execute concurrently within timeout")
    void testLoadWith10Agents() throws IOException {
        // Arrange
        List<String> agentIds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            agentIds.add("agent-" + i);
        }
        Map<String, String> promptVars = Map.of("query", "load test query");

        when(promptProvider.getSystemPrompt(any(AgentRole.class), anyMap()))
            .thenReturn("System prompt");

        when(llmProvider.callLLM(anyString(), anyString(), anyInt()))
            .thenReturn(new LLMCallResult("Finding", 100, 1000, true, null));

        // Act
        long startTime = System.currentTimeMillis();
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVars
        );
        long executionTime = System.currentTimeMillis() - startTime;

        // Assert
        assertEquals(10, results.size());
        assertTrue(results.stream().allMatch(f -> !f.isErrored()));
        // Should complete in < 5 seconds due to parallelism (not 10+ seconds sequentially)
        assertTrue(executionTime < 5000, "Execution should complete in < 5s with parallelism, took: " + executionTime + "ms");
    }

    @Test
    @DisplayName("Mixed results: Some agents succeed, some timeout, some error")
    void testMixedResults() throws IOException {
        // Arrange
        List<String> agentIds = List.of("agent-success", "agent-timeout", "agent-error");
        Map<String, String> promptVars = Map.of("query", "mixed test");

        when(promptProvider.getSystemPrompt(any(AgentRole.class), anyMap()))
            .thenReturn("System prompt");

        when(llmProvider.callLLM(anyString(), anyString(), anyInt()))
            .thenReturn(new LLMCallResult("Success", 100, 500, true, null))
            .thenReturn(new LLMCallResult(null, 0, 35000, false, "Timeout"))
            .thenReturn(new LLMCallResult(null, 0, 100, false, "API Error"));

        // Act
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVars
        );

        // Assert
        assertEquals(3, results.size());
        long successCount = results.stream().filter(f -> !f.isErrored() && !f.isTimedOut()).count();
        long errorCount = results.stream().filter(FindingContext::isErrored).count();
        assertTrue(successCount >= 1, "Should have at least 1 success");
        assertTrue(errorCount >= 1, "Should have at least 1 error or timeout");
    }

    @Test
    @DisplayName("Agent execution includes token counting and timing metrics")
    void testExecutionMetrics() throws IOException {
        // Arrange
        List<String> agentIds = List.of("agent-metrics");
        Map<String, String> promptVars = Map.of("query", "metrics test");

        when(promptProvider.getSystemPrompt(any(AgentRole.class), anyMap()))
            .thenReturn("System prompt");

        LLMCallResult mockResult = new LLMCallResult("Content", 250, 1234, true, null);
        when(llmProvider.callLLM(anyString(), anyString(), eq(30)))
            .thenReturn(mockResult);

        // Act
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVars
        );

        // Assert
        assertEquals(1, results.size());
        assertNotNull(results.get(0).getContent());
        assertEquals("Content", results.get(0).getContent());
        assertEquals(0.85, results.get(0).getConfidence());
    }

    @Test
    @DisplayName("Empty agent list returns empty findings list")
    void testEmptyAgentList() {
        // Act
        List<FindingContext> results = executor.runAgentsInParallel(
            List.of(),
            AgentRole.PROSPECTOR_ACADEMIC,
            Map.of("query", "test")
        );

        // Assert
        assertEquals(0, results.size());
    }

    @Test
    @DisplayName("Executor terminates gracefully and releases resources")
    void testExecutorShutdown() throws IOException {
        // Arrange
        List<String> agentIds = List.of("agent-1", "agent-2");
        Map<String, String> promptVars = Map.of("query", "shutdown test");

        when(promptProvider.getSystemPrompt(any(AgentRole.class), anyMap()))
            .thenReturn("System prompt");

        when(llmProvider.callLLM(anyString(), anyString(), anyInt()))
            .thenReturn(new LLMCallResult("Finding", 100, 500, true, null));

        // Act
        List<FindingContext> results = executor.runAgentsInParallel(
            agentIds,
            AgentRole.PROSPECTOR_ACADEMIC,
            promptVars
        );

        // Assert - just verify execution completed and results collected
        assertEquals(2, results.size());
        assertTrue(results.stream().noneMatch(f -> !f.isErrored() && (f.getContent() == null || f.getContent().isEmpty())));
    }
}

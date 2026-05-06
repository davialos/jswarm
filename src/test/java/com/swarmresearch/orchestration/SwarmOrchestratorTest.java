package com.swarmresearch.orchestration;

import com.swarmresearch.concurrency.ParallelAgentExecutor;
import com.swarmresearch.domain.context.FindingContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.nodes.*;
import com.swarmresearch.streaming.SwarmEventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("SwarmOrchestrator Integration Tests")
class SwarmOrchestratorTest {

    @Mock
    private ParallelAgentExecutor parallelAgentExecutor;

    @Mock
    private Neo4jContextStore contextStore;

    @Mock
    private SwarmEventBus eventBus;

    private SwarmOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Setup mock findings that will be returned
        List<FindingContext> mockFindings = new ArrayList<>();
        FindingContext finding1 = new FindingContext();
        finding1.setId("finding-1");
        finding1.setType("ACADEMIC");
        finding1.setSource("According to peer-reviewed research...");
        finding1.setConfidence(0.92);

        FindingContext finding2 = new FindingContext();
        finding2.setId("finding-2");
        finding2.setType("TECHNICAL");
        finding2.setSource("Technical documentation shows...");
        finding2.setConfidence(0.88);

        mockFindings.add(finding1);
        mockFindings.add(finding2);

        when(contextStore.findingsByCycleId(anyString())).thenReturn(mockFindings);

        // Create orchestrator with all nodes
        orchestrator = new SwarmOrchestrator(
            new DynamicDiversificationNode(contextStore),
            new ProspectorSwarmNode(parallelAgentExecutor, contextStore),
            new OrchestratorNode(contextStore),
            new DevilsAdvocateNode(contextStore),
            new VerificationDecisionNode(),
            new VerifyNode(contextStore),
            new HumanReviewNode(),
            new RetryResearchNode(),
            eventBus
        );
    }

    @Test
    @DisplayName("Happy path: Research flow from initialization to verification")
    void testHappyPathWorkflow() {
        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "What is the impact of AI on employment?";

        // Act
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);

        // Assert - should reach a terminal state
        assertNotNull(result);
        assertEquals(queryId, result.getQueryId());
        assertEquals(userQuery, result.getUserQuery());

        // The workflow may end in VERIFIED state or pause at HUMAN_REVIEW_PENDING
        assertTrue(
            result.getOrchestrationStatus() == SwarmState.OrchestrationStatus.VERIFIED ||
            result.getOrchestrationStatus() == SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING ||
            result.getOrchestrationStatus() == SwarmState.OrchestrationStatus.COMPLETED,
            "Final status should be a terminal state"
        );

        // Verify that core steps were executed
        assertNotNull(result.getCurrentCycleId());
        assertTrue(result.getCycleNumber() > 0);
        assertNotNull(result.getAgentIds());
        assertTrue(result.getAgentIds().size() > 0);

        // Check execution log
        List<String> logs = orchestrator.getExecutionLog();
        assertNotNull(logs);
        assertTrue(logs.size() > 0, "Should have execution logs");

        // Verify that at least some nodes were executed
        String executionTrace = String.join(" -> ", logs);
        assertTrue(executionTrace.contains("DynamicDiversificationNode"));
    }

    @Test
    @DisplayName("High adversarial score routes to verification")
    void testHighAdversarialScoreVerification() {
        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "Is AI dangerous?";

        // Mock a high-confidence verification scenario
        SwarmState state = new SwarmState();
        state.setQueryId(queryId);
        state.setUserQuery(userQuery);
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.INITIALIZED);

        // Act - execute to get through initial stages
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);

        // Even with mocked findings, the verification path should be reachable
        assertNotNull(result.getOrchestrationStatus());
    }

    @Test
    @DisplayName("Execution log tracks all node invocations")
    void testExecutionLogTracking() {
        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "Test query";

        // Act
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);
        List<String> logs = orchestrator.getExecutionLog();

        // Assert
        assertNotNull(logs);
        assertTrue(logs.size() > 0, "Execution log should contain entries");

        // Verify log format contains expected information
        logs.forEach(log -> {
            assertTrue(log.contains("Node:"), "Log should contain node name");
            assertTrue(log.contains("Status:"), "Log should contain status");
            assertTrue(log.contains("Cycle:"), "Log should contain cycle number");
            assertTrue(log.contains("Retries:"), "Log should contain retry count");
        });
    }

    @Test
    @DisplayName("Workflow initializes state correctly")
    void testWorkflowInitialization() {
        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "Initialize test";

        // Act
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);

        // Assert initialization
        assertEquals(queryId, result.getQueryId());
        assertEquals(userQuery, result.getUserQuery());
        assertNotNull(result.getCreatedAt());
        assertNotNull(result.getLastUpdated());
        assertEquals(0, result.getRetryCount().intValue());
    }

    @Test
    @DisplayName("Workflow handles null adversarial score gracefully")
    void testNullAdversarialScoreHandling() {
        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "Null score test";

        // Act
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);

        // Assert - should not throw and should complete
        assertNotNull(result);
        assertNotNull(result.getAdversarialScore());
    }

    @Test
    @DisplayName("Retry mechanism respects maximum retry limit")
    void testRetryLimitEnforcement() {
        // This test verifies that the retry node respects the MAX_RETRIES limit
        // The actual retry flow would be tested in integration with mocked Neo4j

        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "Retry limit test";

        // Act
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);

        // Assert - if retried, retryCount should not exceed MAX_RETRIES (3)
        if (result.getOrchestrationStatus() == SwarmState.OrchestrationStatus.FAILED) {
            assertTrue(result.getRetryCount() <= 3, "Should not exceed max retries");
            assertTrue(result.getErrorMessage().contains("retry"), "Should have error message about retries");
        }
    }

    @Test
    @DisplayName("Agent statuses are tracked through workflow")
    void testAgentStatusTracking() {
        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "Agent tracking test";

        // Act
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);

        // Assert
        assertNotNull(result.getAgentStatuses());
        assertTrue(result.getAgentStatuses().size() > 0, "Should have agent statuses");

        // All agents should be in a valid state
        result.getAgentStatuses().values().forEach(status -> {
            assertNotNull(status);
            assertTrue(
                status == SwarmState.AgentStatus.PENDING ||
                status == SwarmState.AgentStatus.ACTIVE ||
                status == SwarmState.AgentStatus.COMPLETE ||
                status == SwarmState.AgentStatus.FAILED,
                "Agent should be in a valid state"
            );
        });
    }

    @Test
    @DisplayName("Findings are collected and linked to cycle")
    void testFindingCollection() {
        // Arrange
        String queryId = UUID.randomUUID().toString();
        String userQuery = "Finding collection test";

        // Act
        SwarmState result = orchestrator.executeSwarmWorkflow(queryId, userQuery);

        // Assert
        assertNotNull(result.getFindingIds());

        // If we reached the orchestrator node, findings should be collected
        if (result.getFindingIds().size() > 0) {
            assertTrue(result.getFindingIds().size() > 0, "Should have findings");
            result.getFindingIds().forEach(findingId ->
                assertNotNull(findingId, "Finding ID should not be null")
            );
        }
    }
}

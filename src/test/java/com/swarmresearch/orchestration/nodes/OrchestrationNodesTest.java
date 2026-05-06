package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.concurrency.ParallelAgentExecutor;
import com.swarmresearch.domain.context.FindingContext;
import com.swarmresearch.domain.context.ResearchCycleContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.SwarmState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("Orchestration Nodes Unit Tests")
class OrchestrationNodesTest {

    @Mock
    private ParallelAgentExecutor parallelAgentExecutor;

    @Mock
    private Neo4jContextStore contextStore;

    private DynamicDiversificationNode diversificationNode;
    private ProspectorSwarmNode prospectorNode;
    private OrchestratorNode orchestratorNode;
    private DevilsAdvocateNode devilsAdvocateNode;
    private VerificationDecisionNode verificationDecisionNode;
    private VerifyNode verifyNode;
    private HumanReviewNode humanReviewNode;
    private RetryResearchNode retryResearchNode;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        diversificationNode = new DynamicDiversificationNode(contextStore);
        prospectorNode = new ProspectorSwarmNode(parallelAgentExecutor, contextStore);
        orchestratorNode = new OrchestratorNode(contextStore);
        devilsAdvocateNode = new DevilsAdvocateNode(contextStore);
        verificationDecisionNode = new VerificationDecisionNode();
        verifyNode = new VerifyNode(contextStore);
        humanReviewNode = new HumanReviewNode();
        retryResearchNode = new RetryResearchNode();
    }

    @Test
    @DisplayName("DynamicDiversificationNode creates research cycle and prospector agents")
    void testDynamicDiversification() {
        // Arrange
        SwarmState state = new SwarmState();
        state.setQueryId("query-123");
        state.setUserQuery("What is AI?");
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.INITIALIZED);

        // Act
        SwarmState result = diversificationNode.execute(state);

        // Assert
        assertEquals(SwarmState.OrchestrationStatus.PROSPECTORS_ACTIVE, result.getOrchestrationStatus());
        assertNotNull(result.getCurrentCycleId());
        assertEquals(1, result.getCycleNumber().intValue());
        assertEquals(3, result.getAgentIds().size());
        assertEquals(3, result.getAgentStatuses().size());
        result.getAgentStatuses().values().forEach(status ->
            assertEquals(SwarmState.AgentStatus.PENDING, status)
        );

        // Verify Neo4j calls
        verify(contextStore).createResearchCycle(any(ResearchCycleContext.class));
        verify(contextStore).linkQueryToResearchCycle(anyString(), anyString());
        verify(contextStore, times(3)).createAgent(any());
        verify(contextStore, times(3)).linkResearchCycleToAgent(anyString(), anyString());
    }

    @Test
    @DisplayName("ProspectorSwarmNode transitions to findings consolidated")
    void testProspectorSwarm() {
        // Arrange
        SwarmState state = new SwarmState();
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.PROSPECTORS_ACTIVE);
        state.setAgentStatuses(new HashMap<>());
        state.getAgentStatuses().put("agent-1", SwarmState.AgentStatus.PENDING);
        state.getAgentStatuses().put("agent-2", SwarmState.AgentStatus.PENDING);

        // Act
        SwarmState result = prospectorNode.execute(state);

        // Assert
        assertEquals(SwarmState.OrchestrationStatus.FINDINGS_CONSOLIDATED, result.getOrchestrationStatus());
        result.getAgentStatuses().values().forEach(status ->
            assertEquals(SwarmState.AgentStatus.COMPLETE, status)
        );
    }

    @Test
    @DisplayName("OrchestratorNode consolidates findings into draft summary")
    void testOrchestratorConsolidation() {
        // Arrange
        SwarmState state = new SwarmState();
        state.setCurrentCycleId("cycle-123");
        state.setUserQuery("What is machine learning?");
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.PROSPECTORS_ACTIVE);

        List<FindingContext> findings = new ArrayList<>();
        FindingContext finding1 = new FindingContext();
        finding1.setId("finding-1");
        finding1.setType("ACADEMIC");
        finding1.setSource("ML is a subset of AI");
        finding1.setConfidence(0.95);
        findings.add(finding1);

        when(contextStore.findingsByCycleId("cycle-123")).thenReturn(findings);

        // Act
        SwarmState result = orchestratorNode.execute(state);

        // Assert
        assertEquals(SwarmState.OrchestrationStatus.SKEPTICS_ACTIVE, result.getOrchestrationStatus());
        assertNotNull(result.getDraftSummary());
        assertTrue(result.getDraftSummary().contains("What is machine learning?"));
        assertEquals(1, result.getFindingIds().size());

        verify(contextStore).findingsByCycleId("cycle-123");
    }

    @Test
    @DisplayName("VerificationDecisionNode routes based on adversarial score")
    void testVerificationDecisionRouting() {
        // Test VERIFIED route (score > 0.8)
        SwarmState state1 = new SwarmState();
        state1.setAdversarialScore(0.9);
        state1.setOrchestrationStatus(SwarmState.OrchestrationStatus.VERIFICATION_DECIDED);

        SwarmState result1 = verificationDecisionNode.execute(state1);
        assertEquals(SwarmState.OrchestrationStatus.VERIFIED, result1.getOrchestrationStatus());

        // Test HUMAN_REVIEW route (0.6 <= score <= 0.8)
        SwarmState state2 = new SwarmState();
        state2.setAdversarialScore(0.7);
        state2.setOrchestrationStatus(SwarmState.OrchestrationStatus.VERIFICATION_DECIDED);

        SwarmState result2 = verificationDecisionNode.execute(state2);
        assertEquals(SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING, result2.getOrchestrationStatus());

        // Test RETRY route (score < 0.6)
        SwarmState state3 = new SwarmState();
        state3.setAdversarialScore(0.5);
        state3.setOrchestrationStatus(SwarmState.OrchestrationStatus.VERIFICATION_DECIDED);

        SwarmState result3 = verificationDecisionNode.execute(state3);
        assertEquals(SwarmState.OrchestrationStatus.RETRYING, result3.getOrchestrationStatus());
    }

    @Test
    @DisplayName("VerifyNode creates verified facts from findings")
    void testVerifyNode() {
        // Arrange
        SwarmState state = new SwarmState();
        state.setCurrentCycleId("cycle-123");
        state.setFindingIds(Arrays.asList("finding-1", "finding-2"));
        state.setAdversarialScore(0.95);
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.VERIFIED);

        // Act
        SwarmState result = verifyNode.execute(state);

        // Assert
        assertEquals(SwarmState.OrchestrationStatus.COMPLETED, result.getOrchestrationStatus());
        assertEquals(2, result.getVerifiedFactIds().size());

        verify(contextStore, times(2)).createVerifiedFact(any());
        verify(contextStore, times(2)).linkResearchCycleToVerifiedFact(anyString(), anyString());
        verify(contextStore, times(2)).linkFindingToVerifiedFact(anyString(), anyString());
    }

    @Test
    @DisplayName("HumanReviewNode initializes review state")
    void testHumanReviewNode() {
        // Arrange
        SwarmState state = new SwarmState();
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING);

        // Act
        SwarmState result = humanReviewNode.execute(state);

        // Assert
        assertEquals(SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING, result.getOrchestrationStatus());
        assertNotNull(result.getHumanReviewTaskId());
        assertNotNull(result.getHumanReviewState());
        assertEquals(SwarmState.HumanReviewState.HumanReviewStatus.PENDING, result.getHumanReviewState().getStatus());
    }

    @Test
    @DisplayName("RetryResearchNode increments retry count and resets on limit")
    void testRetryResearchNode() {
        // Test successful retry
        SwarmState state1 = new SwarmState();
        state1.setRetryCount(0);
        state1.setCycleNumber(1);
        state1.setOrchestrationStatus(SwarmState.OrchestrationStatus.RETRYING);

        SwarmState result1 = retryResearchNode.execute(state1);
        assertEquals(1, result1.getRetryCount().intValue());
        assertEquals(SwarmState.OrchestrationStatus.PROSPECTORS_ACTIVE, result1.getOrchestrationStatus());

        // Test max retries exceeded
        SwarmState state2 = new SwarmState();
        state2.setRetryCount(3);
        state2.setOrchestrationStatus(SwarmState.OrchestrationStatus.RETRYING);

        SwarmState result2 = retryResearchNode.execute(state2);
        assertEquals(4, result2.getRetryCount().intValue());
        assertEquals(SwarmState.OrchestrationStatus.FAILED, result2.getOrchestrationStatus());
        assertTrue(result2.getErrorMessage().contains("Maximum retry limit"));
    }

    @Test
    @DisplayName("DevilsAdvocateNode spawns skeptic agent")
    void testDevilsAdvocateNode() {
        // Arrange
        SwarmState state = new SwarmState();
        state.setCurrentCycleId("cycle-123");
        state.setDraftSummary("AI is rapidly advancing");
        state.setAgentStatuses(new HashMap<>());
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.FINDINGS_CONSOLIDATED);

        // Act
        SwarmState result = devilsAdvocateNode.execute(state);

        // Assert
        assertEquals(SwarmState.OrchestrationStatus.VERIFICATION_DECIDED, result.getOrchestrationStatus());
        assertNotNull(result.getAdversarialScore());

        verify(contextStore).createAgent(any());
        verify(contextStore).linkResearchCycleToAgent(anyString(), anyString());
        verify(contextStore).createSkepticChallenge(any());
        verify(contextStore).linkResearchCycleToSkepticChallenge(anyString(), anyString());
    }
}

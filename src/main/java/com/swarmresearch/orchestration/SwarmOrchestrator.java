package com.swarmresearch.orchestration;

import com.swarmresearch.api.HumanReviewDecision;
import com.swarmresearch.orchestration.nodes.*;
import com.swarmresearch.streaming.SwarmEvent;
import com.swarmresearch.streaming.SwarmEventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SwarmOrchestrator {
    private final DynamicDiversificationNode dynamicDiversificationNode;
    private final ProspectorSwarmNode prospectorSwarmNode;
    private final OrchestratorNode orchestratorNode;
    private final DevilsAdvocateNode devilsAdvocateNode;
    private final VerificationDecisionNode verificationDecisionNode;
    private final VerifyNode verifyNode;
    private final HumanReviewNode humanReviewNode;
    private final RetryResearchNode retryResearchNode;
    private final SwarmEventBus eventBus;

    // Node execution history for debugging
    private List<String> executionLog;

    public SwarmState executeSwarmWorkflow(String queryId, String userQuery) {
        // Initialize state
        SwarmState state = new SwarmState();
        state.setQueryId(queryId);
        state.setUserQuery(userQuery);
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.INITIALIZED);
        state.setCreatedAt(LocalDateTime.now());
        state.setLastUpdated(LocalDateTime.now());
        state.setRetryCount(0);
        state.setCycleNumber(0);

        executionLog = new ArrayList<>();

        // Execute workflow graph with conditional routing
        return executeGraph(state);
    }

    private SwarmState executeGraph(SwarmState state) {
        // Graph execution with conditional routing based on orchestration status

        while (true) {
            SwarmState.OrchestrationStatus currentStatus = state.getOrchestrationStatus();

            switch (currentStatus) {
                case INITIALIZED:
                    // Node 1: Dynamic Diversification - Create research cycle and spawn prospectors
                    state = dynamicDiversificationNode.execute(state);
                    logExecution("DynamicDiversificationNode", state);
                    break;

                case PROSPECTORS_ACTIVE:
                    // Node 2: Prospector Swarm - Execute prospector agents (Phase 5)
                    state = prospectorSwarmNode.execute(state);
                    logExecution("ProspectorSwarmNode", state);
                    break;

                case FINDINGS_CONSOLIDATED:
                    // Node 3: Orchestrator - Consolidate findings into draft summary
                    state = orchestratorNode.execute(state);
                    logExecution("OrchestratorNode", state);
                    break;

                case SKEPTICS_ACTIVE:
                    // Node 4: Devils Advocate - Spawn skeptic agent and challenge findings
                    state = devilsAdvocateNode.execute(state);
                    logExecution("DevilsAdvocateNode", state);
                    break;

                case VERIFICATION_DECIDED:
                    // Node 5: Verification Decision - Route based on adversarial score
                    state = verificationDecisionNode.execute(state);
                    logExecution("VerificationDecisionNode", state);

                    // Conditional routing after decision
                    Double score = state.getAdversarialScore();
                    if (score == null) {
                        score = 0.0;
                    }

                    if (score > 0.8) {
                        // Route to VerifyNode
                        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.VERIFIED);
                    } else if (score < 0.6) {
                        // Route to RetryResearchNode
                        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.RETRYING);
                    } else {
                        // Route to HumanReviewNode
                        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING);
                    }
                    break;

                case VERIFIED:
                    // Node 6a: Verify - Create verified fact nodes
                    state = verifyNode.execute(state);
                    logExecution("VerifyNode", state);
                    return state; // Terminal node

                case HUMAN_REVIEW_PENDING:
                    // Node 6b: Human Review - Pause for human input (Phase 7 UI integration)
                    state = humanReviewNode.execute(state);
                    logExecution("HumanReviewNode", state);

                    // TODO Phase 7: Wait for human response via WebSocket/SSE before continuing
                    return state; // Paused for human decision

                case RETRYING:
                    // Node 6c: Retry - Increment counter and potentially restart
                    state = retryResearchNode.execute(state);
                    logExecution("RetryResearchNode", state);

                    // Check if we should retry or fail
                    if (state.getRetryCount() <= 3 && !SwarmState.OrchestrationStatus.FAILED.equals(state.getOrchestrationStatus())) {
                        // Reset to INITIALIZED to start new cycle
                        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.INITIALIZED);
                    } else {
                        return state; // Terminal: failed
                    }
                    break;

                case COMPLETED:
                case FAILED:
                    // Terminal states
                    logExecution("Terminal: " + currentStatus, state);
                    return state;

                case HUMAN_REVIEW_COMPLETED:
                    // After human decision (from Phase 7 UI)
                    // Process human review result and either verify or retry
                    if (state.getHumanReviewState() != null &&
                        SwarmState.HumanReviewState.HumanReviewStatus.APPROVED.equals(
                            state.getHumanReviewState().getStatus()
                        )) {
                        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.VERIFIED);
                    } else {
                        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.RETRYING);
                    }
                    break;

                default:
                    logExecution("Unknown status: " + currentStatus, state);
                    state.setOrchestrationStatus(SwarmState.OrchestrationStatus.FAILED);
                    state.setErrorMessage("Unknown orchestration status: " + currentStatus);
                    return state;
            }
        }
    }

    private void logExecution(String nodeName, SwarmState state) {
        String log = String.format("[%s] Node: %s | Status: %s | Cycle: %d | Retries: %d",
            LocalDateTime.now(),
            nodeName,
            state.getOrchestrationStatus(),
            state.getCycleNumber(),
            state.getRetryCount()
        );
        executionLog.add(log);
    }

    public List<String> getExecutionLog() {
        return executionLog;
    }

    public Mono<SwarmState> executeResearchAsync(String queryId, String userQuery) {
        return Mono.fromCallable(() -> {
            log.info("Starting async research for queryId: {}", queryId);
            SwarmState state = executeSwarmWorkflow(queryId, userQuery);

            if (SwarmState.OrchestrationStatus.COMPLETED.equals(state.getOrchestrationStatus()) ||
                SwarmState.OrchestrationStatus.VERIFIED.equals(state.getOrchestrationStatus())) {
                eventBus.emit(SwarmEvent.researchComplete(queryId));
                eventBus.complete(queryId);
            } else if (SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING.equals(state.getOrchestrationStatus())) {
                eventBus.emit(SwarmEvent.humanReviewNeeded(queryId, state.getHumanReviewTaskId()));
            } else if (SwarmState.OrchestrationStatus.FAILED.equals(state.getOrchestrationStatus())) {
                eventBus.emit(SwarmEvent.researchFailed(queryId, state.getErrorMessage()));
                eventBus.complete(queryId);
            }

            return state;
        }).subscribeOn(Schedulers.parallel());
    }

    public Mono<Void> resumeFromHumanReview(String queryId, HumanReviewDecision decision) {
        return Mono.fromRunnable(() -> {
            log.info("Resuming from human review: {} - {}", queryId, decision.getDecision());

            if ("APPROVE".equalsIgnoreCase(decision.getDecision())) {
                eventBus.emit(SwarmEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .eventType("HUMAN_DECISION_APPROVED")
                    .timestamp(LocalDateTime.now())
                    .queryId(queryId)
                    .message("Human decision: APPROVED")
                    .build());
                eventBus.emit(SwarmEvent.researchComplete(queryId));
                eventBus.complete(queryId);
            } else if ("RETRY".equalsIgnoreCase(decision.getDecision())) {
                eventBus.emit(SwarmEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .eventType("HUMAN_DECISION_RETRY")
                    .timestamp(LocalDateTime.now())
                    .queryId(queryId)
                    .message("Human decision: RETRY")
                    .build());
            } else {
                eventBus.emit(SwarmEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .eventType("HUMAN_DECISION_REJECTED")
                    .timestamp(LocalDateTime.now())
                    .queryId(queryId)
                    .message("Human decision: REJECTED")
                    .build());
                eventBus.complete(queryId);
            }
        });
    }
}

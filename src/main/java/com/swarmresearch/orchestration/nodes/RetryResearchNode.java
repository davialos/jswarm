package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.orchestration.SwarmState;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class RetryResearchNode {
    private static final int MAX_RETRIES = 3;

    public SwarmState execute(SwarmState state) {
        // Increment retry counter
        Integer currentRetries = state.getRetryCount() != null ? state.getRetryCount() : 0;
        state.setRetryCount(currentRetries + 1);

        if (state.getRetryCount() <= MAX_RETRIES) {
            // Reset to prospectors phase for another round
            state.setOrchestrationStatus(SwarmState.OrchestrationStatus.PROSPECTORS_ACTIVE);
            state.setCycleNumber((state.getCycleNumber() != null ? state.getCycleNumber() : 0) + 1);

            // Clear previous findings and agents for next iteration
            state.setAgentIds(null);
            state.setFindingIds(null);
            state.setAgentStatuses(null);
            state.setCurrentCycleId(null);
            state.setAdversarialScore(0.0);
            state.setDraftSummary(null);

            state.setLastUpdated(LocalDateTime.now());
        } else {
            // Max retries exceeded
            state.setOrchestrationStatus(SwarmState.OrchestrationStatus.FAILED);
            state.setErrorMessage("Maximum retry limit (" + MAX_RETRIES + ") exceeded. Research could not be verified.");
            state.setLastUpdated(LocalDateTime.now());
        }

        return state;
    }
}

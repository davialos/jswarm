package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.orchestration.SwarmState;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class HumanReviewNode {

    public SwarmState execute(SwarmState state) {
        // Create human review task
        String reviewTaskId = UUID.randomUUID().toString();
        state.setHumanReviewTaskId(reviewTaskId);

        // Initialize human review state
        SwarmState.HumanReviewState reviewState = new SwarmState.HumanReviewState();
        reviewState.setStatus(SwarmState.HumanReviewState.HumanReviewStatus.PENDING);
        reviewState.setApprovedFindingIds(null);
        reviewState.setRejectedFindingIds(null);
        reviewState.setReviewerNotes(null);

        state.setHumanReviewState(reviewState);
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING);
        state.setLastUpdated(LocalDateTime.now());

        // TODO Phase 7: Integrate with WebFlux SSE to push human review task to dashboard UI
        // - Send reviewTaskId to frontend via Server-Sent Events
        // - Wait for human response via WebSocket or HTTP callback
        // - Update reviewState.status and finding approvals/rejections from UI

        return state;
    }
}

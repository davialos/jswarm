package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.orchestration.SwarmState;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class VerificationDecisionNode {

    public SwarmState execute(SwarmState state) {
        // This node makes routing decisions based on adversarial score
        // The actual routing is handled by LangGraph conditional edges
        // This method just updates state metadata for the decision

        Double score = state.getAdversarialScore();
        if (score == null) {
            score = 0.0;
        }

        // Determine routing decision (metadata only; LangGraph handles actual routing)
        String routingDecision;
        if (score > 0.8) {
            routingDecision = "VERIFIED";
            state.setOrchestrationStatus(SwarmState.OrchestrationStatus.VERIFIED);
        } else if (score < 0.6) {
            routingDecision = "RETRY_RESEARCH";
            state.setOrchestrationStatus(SwarmState.OrchestrationStatus.RETRYING);
        } else {
            routingDecision = "HUMAN_REVIEW";
            state.setOrchestrationStatus(SwarmState.OrchestrationStatus.HUMAN_REVIEW_PENDING);
        }

        state.setLastUpdated(LocalDateTime.now());

        // Note: LangGraph's conditional routing will use this state to decide
        // which edge to traverse (VerifyNode, RetryResearchNode, or HumanReviewNode)

        return state;
    }
}

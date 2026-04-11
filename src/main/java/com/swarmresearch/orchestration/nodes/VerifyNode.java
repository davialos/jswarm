package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.domain.context.VerifiedFactContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.SwarmState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class VerifyNode {
    private final Neo4jContextStore contextStore;

    public SwarmState execute(SwarmState state) {
        // Create VerifiedFact nodes from findings that passed adversarial review
        List<String> verifiedFactIds = new ArrayList<>();

        if (state.getFindingIds() != null) {
            for (String findingId : state.getFindingIds()) {
                String verifiedFactId = UUID.randomUUID().toString();
                VerifiedFactContext verifiedFact = new VerifiedFactContext();
                verifiedFact.setId(verifiedFactId);
                verifiedFact.setEvidenceIds(new ArrayList<>());
                verifiedFact.setReviewerNotes("Passed adversarial review with score: " + state.getAdversarialScore());
                verifiedFact.setCreatedAt(LocalDateTime.now());

                contextStore.createVerifiedFact(verifiedFact);
                contextStore.linkResearchCycleToVerifiedFact(state.getCurrentCycleId(), verifiedFactId);
                contextStore.linkFindingToVerifiedFact(findingId, verifiedFactId);

                verifiedFactIds.add(verifiedFactId);
            }
        }

        state.setVerifiedFactIds(verifiedFactIds);
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.COMPLETED);
        state.setLastUpdated(LocalDateTime.now());

        return state;
    }
}

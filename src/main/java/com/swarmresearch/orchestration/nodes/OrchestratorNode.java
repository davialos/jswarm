package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.domain.context.FindingContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.SwarmState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrchestratorNode {
    private final Neo4jContextStore contextStore;

    public SwarmState execute(SwarmState state) {
        // Fetch all findings from current research cycle
        List<FindingContext> findings = contextStore.findingsByCycleId(state.getCurrentCycleId());

        // Build findings summary for draft consolidation
        String findingsSummary = findings.stream()
            .map(f -> String.format("- [%s] %s (confidence: %.2f)", f.getType(), f.getSource(), f.getConfidence()))
            .collect(Collectors.joining("\n"));

        // TODO Phase 5: Call LLM consolidation prompt via LangChain4j
        // For now, create a basic draft from findings
        String draftSummary = generateDraftSummary(state.getUserQuery(), findingsSummary);

        // Update state with consolidated findings
        state.setDraftSummary(draftSummary);
        state.setFindingIds(findings.stream().map(FindingContext::getId).collect(Collectors.toList()));
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.SKEPTICS_ACTIVE);
        state.setLastUpdated(LocalDateTime.now());

        return state;
    }

    private String generateDraftSummary(String query, String findings) {
        // Placeholder: Generate basic consolidation without LLM
        // Phase 5 will replace this with actual LangChain4j LLM call
        return String.format(
            "Research Summary for Query: %s\n\nConsolidated Findings:\n%s\n\nNote: This is a preliminary consolidation. Phase 5 will add LLM-based synthesis.",
            query, findings
        );
    }
}

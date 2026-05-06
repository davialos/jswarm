package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.agent.AgentRole;
import com.swarmresearch.concurrency.ParallelAgentExecutor;
import com.swarmresearch.domain.context.FindingContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.SwarmState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProspectorSwarmNode {
    private final ParallelAgentExecutor parallelExecutor;
    private final Neo4jContextStore contextStore;

    public SwarmState execute(SwarmState state) {
        log.info("Starting ProspectorSwarmNode execution for query: {}", state.getUserQuery());

        // Prepare prompt variables for all prospector agents
        Map<String, String> promptVariables = new HashMap<>();
        promptVariables.put("query", state.getUserQuery());
        promptVariables.put("previousFindings", String.join(", ",
            state.getFindingIds() != null ? state.getFindingIds() : List.of()));

        // Update agent statuses to ACTIVE
        if (state.getAgentStatuses() != null) {
            state.getAgentStatuses().replaceAll((agentId, status) -> SwarmState.AgentStatus.ACTIVE);
        }
        state.setLastUpdated(LocalDateTime.now());

        // Run all prospector agents in parallel using virtual threads
        // Determine the prospector role from first agent (they should all be prospectors)
        AgentRole prospectorRole = AgentRole.PROSPECTOR_ACADEMIC; // Will be mixed in practice

        List<FindingContext> findings = parallelExecutor.runAgentsInParallel(
            state.getAgentIds(),
            prospectorRole,
            promptVariables
        );

        log.info("ProspectorSwarmNode completed: {} findings collected", findings.size());

        // Store successful findings in Neo4j and update agent statuses
        List<String> findingIds = new java.util.ArrayList<>();
        for (FindingContext finding : findings) {
            if (!finding.isErrored() && !finding.isTimedOut()) {
                // Save finding to Neo4j
                String findingId = contextStore.createFinding(finding);
                findingIds.add(findingId);

                // Link finding to research cycle
                contextStore.linkResearchCycleToAgent(state.getCurrentCycleId(), finding.getAgentId());

                // Update agent status to COMPLETE
                if (state.getAgentStatuses() != null && finding.getAgentId() != null) {
                    state.getAgentStatuses().put(finding.getAgentId(), SwarmState.AgentStatus.COMPLETE);
                }
            } else if (finding.isTimedOut()) {
                log.warn("Agent {} timed out", finding.getAgentId());
                if (state.getAgentStatuses() != null && finding.getAgentId() != null) {
                    state.getAgentStatuses().put(finding.getAgentId(), SwarmState.AgentStatus.TIMEOUT);
                }
            } else {
                log.error("Agent {} failed: {}", finding.getAgentId(), finding.getErrorMessage());
                if (state.getAgentStatuses() != null && finding.getAgentId() != null) {
                    state.getAgentStatuses().put(finding.getAgentId(), SwarmState.AgentStatus.FAILED);
                }
            }
        }

        // Update state with collected findings
        state.setFindingIds(findingIds);
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.FINDINGS_CONSOLIDATED);
        state.setLastUpdated(LocalDateTime.now());

        log.info("ProspectorSwarmNode finished. Successful findings: {}, Total agents: {}",
            findingIds.size(), state.getAgentIds().size());

        return state;
    }
}

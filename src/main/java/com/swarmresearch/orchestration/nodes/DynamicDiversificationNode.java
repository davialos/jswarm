package com.swarmresearch.orchestration.nodes;

import com.swarmresearch.agent.AgentRole;
import com.swarmresearch.domain.context.AgentContext;
import com.swarmresearch.domain.context.ResearchCycleContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.SwarmState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class DynamicDiversificationNode {
    private final Neo4jContextStore contextStore;

    public SwarmState execute(SwarmState state) {
        // Create research cycle
        String cycleId = UUID.randomUUID().toString();
        ResearchCycleContext cycle = new ResearchCycleContext();
        cycle.setId(cycleId);
        cycle.setCycleNumber(state.getCycleNumber() != null ? state.getCycleNumber() : 1);
        cycle.setStatus("ACTIVE");
        cycle.setCreatedAt(LocalDateTime.now());
        cycle.setStartedAt(LocalDateTime.now());

        String createdCycleId = contextStore.createResearchCycle(cycle);

        // Link cycle to query with SPAWNS relationship
        contextStore.linkQueryToResearchCycle(state.getQueryId(), createdCycleId);

        // Create 3 prospector agents (one for each role)
        List<String> agentIds = new ArrayList<>();
        Map<String, SwarmState.AgentStatus> agentStatuses = new HashMap<>();

        AgentRole[] prospectorRoles = {
            AgentRole.PROSPECTOR_ACADEMIC,
            AgentRole.PROSPECTOR_SOCIAL,
            AgentRole.PROSPECTOR_TECHNICAL
        };

        for (AgentRole role : prospectorRoles) {
            String agentId = UUID.randomUUID().toString();

            AgentContext agent = new AgentContext();
            agent.setId(agentId);
            agent.setRole(role.name());
            agent.setStatus("PENDING");
            agent.setCreatedAt(LocalDateTime.now());
            agent.setCycleId(createdCycleId);

            contextStore.createAgent(agent);
            contextStore.linkResearchCycleToAgent(createdCycleId, agentId);

            agentIds.add(agentId);
            agentStatuses.put(agentId, SwarmState.AgentStatus.PENDING);
        }

        // Update state
        state.setCurrentCycleId(createdCycleId);
        state.setCycleNumber((state.getCycleNumber() != null ? state.getCycleNumber() : 0) + 1);
        state.setAgentIds(agentIds);
        state.setAgentStatuses(agentStatuses);
        state.setOrchestrationStatus(SwarmState.OrchestrationStatus.PROSPECTORS_ACTIVE);
        state.setLastUpdated(LocalDateTime.now());
        state.setChallengedFindingIds(new ArrayList<>());
        state.setAdversarialScore(0.0);
        state.setRetryCount(state.getRetryCount() != null ? state.getRetryCount() : 0);

        return state;
    }
}

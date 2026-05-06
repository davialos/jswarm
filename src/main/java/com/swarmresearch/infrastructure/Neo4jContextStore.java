package com.swarmresearch.infrastructure;

import java.util.List;
import java.util.Optional;
import com.swarmresearch.domain.context.*;

public interface Neo4jContextStore {

    // Query operations
    QueryContext createQuery(String text);
    Optional<QueryContext> getQuery(String queryId);
    List<QueryContext> getAllQueries();
    void updateQueryStatus(String queryId, String status);

    // ResearchCycle operations
    ResearchCycleContext createResearchCycle(String queryId);
    Optional<ResearchCycleContext> getResearchCycle(String cycleId);
    List<ResearchCycleContext> getCyclesByQuery(String queryId);

    // Agent operations
    AgentContext createAgent(String cycleId, String name, String role);
    Optional<AgentContext> getAgent(String agentId);
    List<AgentContext> getAgentsByCycle(String cycleId);
    void updateAgentStatus(String agentId, String status);

    // Finding operations
    FindingContext createFinding(String agentId, String content, String type, String source, double confidence);
    Optional<FindingContext> getFinding(String findingId);
    List<FindingContext> getFindingsByAgent(String agentId);
    List<FindingContext> getFindingsByCycle(String cycleId);
    List<FindingContext> getFindingsByType(String type);

    // SkepticChallenge operations
    SkepticChallengeContext createChallenge(String findingId, String skepticAgentId, String type, String content, int severity);
    List<SkepticChallengeContext> getChallengesByFinding(String findingId);

    // VerifiedFact operations
    VerifiedFactContext createVerifiedFact(String content, List<String> evidenceIds, double confidence, String reviewerNotes);
    List<VerifiedFactContext> getVerifiedFactsByCycle(String cycleId);

    // GraphRAG (entity linking)
    List<FindingContext> findRelatedFindings(String entityContent, String excludeCycleId, int limit);

    // Relationship operations
    void linkFindingToChallenge(String findingId, String challengeId);
    void linkFindingAsVerified(String findingId, String verifiedFactId);
    void linkFindingsForEntityMention(String findingId1, String findingId2);

    // Phase 4: Overloaded methods for orchestration with context objects
    String createResearchCycle(ResearchCycleContext cycle);
    String createAgent(AgentContext agent);
    String createFinding(FindingContext finding);
    String createSkepticChallenge(SkepticChallengeContext challenge);
    String createVerifiedFact(VerifiedFactContext verifiedFact);

    // Phase 4: Relationship linking methods for orchestration
    void linkQueryToResearchCycle(String queryId, String cycleId);
    void linkResearchCycleToAgent(String cycleId, String agentId);
    void linkResearchCycleToSkepticChallenge(String cycleId, String challengeId);
    void linkResearchCycleToVerifiedFact(String cycleId, String verifiedFactId);
    void linkFindingToVerifiedFact(String findingId, String verifiedFactId);

    // Phase 4: Query methods for orchestration
    List<FindingContext> findingsByCycleId(String cycleId);
}

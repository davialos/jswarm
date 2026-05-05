package com.swarmresearch.infrastructure;

import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;
import org.neo4j.driver.Transaction;
import org.neo4j.driver.Result;
import org.neo4j.driver.Record;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;

import com.swarmresearch.domain.context.*;

import static org.neo4j.driver.Values.parameters;

@Service
public class Neo4jContextStoreImpl implements Neo4jContextStore {

    private final Driver driver;

    public Neo4jContextStoreImpl(Driver driver) {
        this.driver = driver;
    }

    // ==================== QUERY OPERATIONS ====================

    @Override
    public QueryContext createQuery(String text) {
        String queryId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                String cypher = "CREATE (q:Query {id: $id, text: $text, createdAt: $createdAt, status: $status}) RETURN q";
                tx.run(cypher,
                    parameters("id", queryId, "text", text, "createdAt", now, "status", "ACTIVE")
                );
                return null;
            });
        }

        return new QueryContext(queryId, text, now, "ACTIVE");
    }

    @Override
    public Optional<QueryContext> getQuery(String queryId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (q:Query {id: $id}) RETURN q.id, q.text, q.createdAt, q.status";
                Result result = tx.run(cypher, parameters("id", queryId));

                if (result.hasNext()) {
                    Record record = result.next();
                    return Optional.of(new QueryContext(
                        record.get("q.id").asString(),
                        record.get("q.text").asString(),
                        record.get("q.createdAt").asLocalDateTime(),
                        record.get("q.status").asString()
                    ));
                }
                return Optional.empty();
            });
        }
    }

    @Override
    public List<QueryContext> getAllQueries() {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (q:Query) RETURN q.id, q.text, q.createdAt, q.status ORDER BY q.createdAt DESC";
                Result result = tx.run(cypher);

                List<QueryContext> queries = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    queries.add(new QueryContext(
                        record.get("q.id").asString(),
                        record.get("q.text").asString(),
                        record.get("q.createdAt").asLocalDateTime(),
                        record.get("q.status").asString()
                    ));
                }
                return queries;
            });
        }
    }

    @Override
    public void updateQueryStatus(String queryId, String status) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("MATCH (q:Query {id: $id}) SET q.status = $status",
                    parameters("id", queryId, "status", status))
            );
        }
    }

    // ==================== RESEARCH CYCLE OPERATIONS ====================

    @Override
    public ResearchCycleContext createResearchCycle(String queryId) {
        String cycleId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                String cypher = """
                    MATCH (q:Query {id: $queryId})
                    CREATE (rc:ResearchCycle {id: $cycleId, queryId: $queryId, cycleNumber: 1, status: $status, startedAt: $startedAt})
                    CREATE (q)-[:SPAWNS]->(rc)
                    RETURN rc
                    """;
                tx.run(cypher,
                    parameters("queryId", queryId, "cycleId", cycleId, "status", "IN_PROGRESS", "startedAt", now)
                );
                return null;
            });
        }

        return new ResearchCycleContext(cycleId, queryId, 1, "IN_PROGRESS", now, null);
    }

    @Override
    public Optional<ResearchCycleContext> getResearchCycle(String cycleId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (rc:ResearchCycle {id: $id}) RETURN rc.id, rc.queryId, rc.cycleNumber, rc.status, rc.startedAt, rc.completedAt";
                Result result = tx.run(cypher, parameters("id", cycleId));

                if (result.hasNext()) {
                    Record record = result.next();
                    var completedAt = record.get("rc.completedAt").isNull() ? null : record.get("rc.completedAt").asLocalDateTime();
                    return Optional.of(new ResearchCycleContext(
                        record.get("rc.id").asString(),
                        record.get("rc.queryId").asString(),
                        record.get("rc.cycleNumber").asInt(),
                        record.get("rc.status").asString(),
                        record.get("rc.startedAt").asLocalDateTime(),
                        completedAt
                    ));
                }
                return Optional.empty();
            });
        }
    }

    @Override
    public List<ResearchCycleContext> getCyclesByQuery(String queryId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (q:Query {id: $queryId})-[:SPAWNS]->(rc:ResearchCycle) RETURN rc.id, rc.queryId, rc.cycleNumber, rc.status, rc.startedAt, rc.completedAt ORDER BY rc.cycleNumber";
                Result result = tx.run(cypher, parameters("queryId", queryId));

                List<ResearchCycleContext> cycles = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    var completedAt = record.get("rc.completedAt").isNull() ? null : record.get("rc.completedAt").asLocalDateTime();
                    cycles.add(new ResearchCycleContext(
                        record.get("rc.id").asString(),
                        record.get("rc.queryId").asString(),
                        record.get("rc.cycleNumber").asInt(),
                        record.get("rc.status").asString(),
                        record.get("rc.startedAt").asLocalDateTime(),
                        completedAt
                    ));
                }
                return cycles;
            });
        }
    }

    // ==================== AGENT OPERATIONS ====================

    @Override
    public AgentContext createAgent(String cycleId, String name, String role) {
        String agentId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                String cypher = """
                    MATCH (rc:ResearchCycle {id: $cycleId})
                    CREATE (a:Agent {id: $agentId, cycleId: $cycleId, name: $name, role: $role, status: $status, createdAt: $createdAt})
                    CREATE (rc)-[:INCLUDES]->(a)
                    RETURN a
                    """;
                tx.run(cypher,
                    parameters("cycleId", cycleId, "agentId", agentId, "name", name, "role", role, "status", "PENDING", "createdAt", now)
                );
                return null;
            });
        }

        return new AgentContext(agentId, cycleId, name, role, "PENDING", now);
    }

    @Override
    public Optional<AgentContext> getAgent(String agentId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (a:Agent {id: $id}) RETURN a.id, a.cycleId, a.name, a.role, a.status, a.createdAt";
                Result result = tx.run(cypher, parameters("id", agentId));

                if (result.hasNext()) {
                    Record record = result.next();
                    return Optional.of(new AgentContext(
                        record.get("a.id").asString(),
                        record.get("a.cycleId").asString(),
                        record.get("a.name").asString(),
                        record.get("a.role").asString(),
                        record.get("a.status").asString(),
                        record.get("a.createdAt").asLocalDateTime()
                    ));
                }
                return Optional.empty();
            });
        }
    }

    @Override
    public List<AgentContext> getAgentsByCycle(String cycleId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (rc:ResearchCycle {id: $cycleId})-[:INCLUDES]->(a:Agent) RETURN a.id, a.cycleId, a.name, a.role, a.status, a.createdAt";
                Result result = tx.run(cypher, parameters("cycleId", cycleId));

                List<AgentContext> agents = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    agents.add(new AgentContext(
                        record.get("a.id").asString(),
                        record.get("a.cycleId").asString(),
                        record.get("a.name").asString(),
                        record.get("a.role").asString(),
                        record.get("a.status").asString(),
                        record.get("a.createdAt").asLocalDateTime()
                    ));
                }
                return agents;
            });
        }
    }

    @Override
    public void updateAgentStatus(String agentId, String status) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("MATCH (a:Agent {id: $id}) SET a.status = $status",
                    parameters("id", agentId, "status", status))
            );
        }
    }

    // ==================== FINDING OPERATIONS ====================

    @Override
    public FindingContext createFinding(String agentId, String content, String type, String source, double confidence) {
        String findingId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                String cypher = """
                    MATCH (a:Agent {id: $agentId})
                    CREATE (f:Finding {id: $findingId, agentId: $agentId, content: $content, type: $type, source: $source, confidence: $confidence, createdAt: $createdAt})
                    CREATE (a)-[:DISCOVERS]->(f)
                    RETURN f
                    """;
                tx.run(cypher,
                    parameters("agentId", agentId, "findingId", findingId, "content", content, "type", type, "source", source, "confidence", confidence, "createdAt", now)
                );
                return null;
            });
        }

        FindingContext finding = new FindingContext();
        finding.setId(findingId);
        finding.setAgentId(agentId);
        finding.setContent(content);
        finding.setType(type);
        finding.setSource(source);
        finding.setConfidence(confidence);
        finding.setCreatedAt(now);
        finding.setTimedOut(false);
        finding.setErrored(false);
        return finding;
    }

    @Override
    public Optional<FindingContext> getFinding(String findingId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (f:Finding {id: $id}) RETURN f.id, f.agentId, f.content, f.type, f.source, f.confidence, f.createdAt";
                Result result = tx.run(cypher, parameters("id", findingId));

                if (result.hasNext()) {
                    Record record = result.next();
                    FindingContext finding = new FindingContext();
                    finding.setId(record.get("f.id").asString());
                    finding.setAgentId(record.get("f.agentId").asString());
                    finding.setContent(record.get("f.content").asString());
                    finding.setType(record.get("f.type").asString());
                    finding.setSource(record.get("f.source").asString());
                    finding.setConfidence(record.get("f.confidence").asDouble());
                    finding.setCreatedAt(record.get("f.createdAt").asLocalDateTime());
                    finding.setTimedOut(false);
                    finding.setErrored(false);
                    return Optional.of(finding);
                }
                return Optional.empty();
            });
        }
    }

    @Override
    public List<FindingContext> getFindingsByAgent(String agentId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (a:Agent {id: $agentId})-[:DISCOVERS]->(f:Finding) RETURN f.id, f.agentId, f.content, f.type, f.source, f.confidence, f.createdAt";
                Result result = tx.run(cypher, parameters("agentId", agentId));

                return buildFindingList(result);
            });
        }
    }

    @Override
    public List<FindingContext> getFindingsByCycle(String cycleId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = """
                    MATCH (rc:ResearchCycle {id: $cycleId})-[:INCLUDES]->(a:Agent)-[:DISCOVERS]->(f:Finding)
                    RETURN f.id, f.agentId, f.content, f.type, f.source, f.confidence, f.createdAt
                    """;
                Result result = tx.run(cypher, parameters("cycleId", cycleId));

                return buildFindingList(result);
            });
        }
    }

    @Override
    public List<FindingContext> getFindingsByType(String type) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (f:Finding {type: $type}) RETURN f.id, f.agentId, f.content, f.type, f.source, f.confidence, f.createdAt";
                Result result = tx.run(cypher, parameters("type", type));

                return buildFindingList(result);
            });
        }
    }

    private List<FindingContext> buildFindingList(Result result) {
        List<FindingContext> findings = new ArrayList<>();
        while (result.hasNext()) {
            Record record = result.next();
            FindingContext finding = new FindingContext();
            finding.setId(record.get("f.id").asString());
            finding.setAgentId(record.get("f.agentId").asString());
            finding.setContent(record.get("f.content").asString());
            finding.setType(record.get("f.type").asString());
            finding.setSource(record.get("f.source").asString());
            finding.setConfidence(record.get("f.confidence").asDouble());
            finding.setCreatedAt(record.get("f.createdAt").asLocalDateTime());
            finding.setTimedOut(false);
            finding.setErrored(false);
            findings.add(finding);
        }
        return findings;
    }

    // ==================== SKEPTIC CHALLENGE OPERATIONS ====================

    @Override
    public SkepticChallengeContext createChallenge(String findingId, String skepticAgentId, String type, String content, int severity) {
        String challengeId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                String cypher = """
                    MATCH (f:Finding {id: $findingId})
                    CREATE (sc:SkepticChallenge {id: $challengeId, findingId: $findingId, skepticAgentId: $skepticAgentId, type: $type, content: $content, severity: $severity, createdAt: $createdAt})
                    CREATE (f)-[:CHALLENGED_BY]->(sc)
                    RETURN sc
                    """;
                tx.run(cypher,
                    parameters("findingId", findingId, "challengeId", challengeId, "skepticAgentId", skepticAgentId, "type", type, "content", content, "severity", severity, "createdAt", now)
                );
                return null;
            });
        }

        return new SkepticChallengeContext(challengeId, findingId, skepticAgentId, type, content, severity, now);
    }

    @Override
    public List<SkepticChallengeContext> getChallengesByFinding(String findingId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = "MATCH (f:Finding {id: $findingId})-[:CHALLENGED_BY]->(sc:SkepticChallenge) RETURN sc.id, sc.findingId, sc.skepticAgentId, sc.type, sc.content, sc.severity, sc.createdAt";
                Result result = tx.run(cypher, parameters("findingId", findingId));

                List<SkepticChallengeContext> challenges = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    challenges.add(new SkepticChallengeContext(
                        record.get("sc.id").asString(),
                        record.get("sc.findingId").asString(),
                        record.get("sc.skepticAgentId").asString(),
                        record.get("sc.type").asString(),
                        record.get("sc.content").asString(),
                        record.get("sc.severity").asInt(),
                        record.get("sc.createdAt").asLocalDateTime()
                    ));
                }
                return challenges;
            });
        }
    }

    // ==================== VERIFIED FACT OPERATIONS ====================

    @Override
    public VerifiedFactContext createVerifiedFact(String content, List<String> evidenceIds, double confidence, String reviewerNotes) {
        String factId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                String cypher = "CREATE (vf:VerifiedFact {id: $factId, content: $content, evidenceIds: $evidenceIds, confidence: $confidence, reviewerNotes: $reviewerNotes, verifiedAt: $verifiedAt}) RETURN vf";
                tx.run(cypher,
                    parameters("factId", factId, "content", content, "evidenceIds", evidenceIds, "confidence", confidence, "reviewerNotes", reviewerNotes, "verifiedAt", now)
                );
                return null;
            });
        }

        return new VerifiedFactContext(factId, content, evidenceIds, confidence, reviewerNotes, now);
    }

    @Override
    public List<VerifiedFactContext> getVerifiedFactsByCycle(String cycleId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = """
                    MATCH (rc:ResearchCycle {id: $cycleId})-[:INCLUDES]->(a:Agent)-[:DISCOVERS]->(f:Finding)-[:VERIFIED_AS]->(vf:VerifiedFact)
                    RETURN vf.id, vf.content, vf.evidenceIds, vf.confidence, vf.reviewerNotes, vf.verifiedAt
                    """;
                Result result = tx.run(cypher, parameters("cycleId", cycleId));

                List<VerifiedFactContext> facts = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    var evidenceIds = record.get("vf.evidenceIds").asList(v -> v.asString());
                    var reviewerNotes = record.get("vf.reviewerNotes").isNull() ? "" : record.get("vf.reviewerNotes").asString();
                    facts.add(new VerifiedFactContext(
                        record.get("vf.id").asString(),
                        record.get("vf.content").asString(),
                        evidenceIds,
                        record.get("vf.confidence").asDouble(),
                        reviewerNotes,
                        record.get("vf.verifiedAt").asLocalDateTime()
                    ));
                }
                return facts;
            });
        }
    }

    // ==================== GRAPHRAG (ENTITY LINKING) ====================

    @Override
    public List<FindingContext> findRelatedFindings(String entityContent, String excludeCycleId, int limit) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = """
                    MATCH (f:Finding)
                    WHERE f.content CONTAINS $entity
                    AND NOT EXISTS((rc:ResearchCycle {id: $excludeCycleId})-[:INCLUDES]->(a:Agent)-[:DISCOVERS]->(f))
                    RETURN f.id, f.agentId, f.content, f.type, f.source, f.confidence, f.createdAt
                    ORDER BY f.createdAt DESC
                    LIMIT $limit
                    """;
                Result result = tx.run(cypher,
                    parameters("entity", entityContent, "excludeCycleId", excludeCycleId, "limit", limit)
                );

                return buildFindingList(result);
            });
        }
    }

    // ==================== RELATIONSHIP OPERATIONS ====================

    @Override
    public void linkFindingToChallenge(String findingId, String challengeId) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (f:Finding {id: $findingId}), (sc:SkepticChallenge {id: $challengeId})
                    CREATE (f)-[:CHALLENGED_BY]->(sc)
                    """,
                    parameters("findingId", findingId, "challengeId", challengeId))
            );
        }
    }

    @Override
    public void linkFindingAsVerified(String findingId, String verifiedFactId) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (f:Finding {id: $findingId}), (vf:VerifiedFact {id: $verifiedFactId})
                    CREATE (f)-[:VERIFIED_AS]->(vf)
                    """,
                    parameters("findingId", findingId, "verifiedFactId", verifiedFactId))
            );
        }
    }

    @Override
    public void linkFindingsForEntityMention(String findingId1, String findingId2) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (f1:Finding {id: $findingId1}), (f2:Finding {id: $findingId2})
                    CREATE (f1)-[:LINKS_TO]->(f2)
                    """,
                    parameters("findingId1", findingId1, "findingId2", findingId2))
            );
        }
    }

    // ==================== PHASE 4: ORCHESTRATION OPERATIONS ====================

    @Override
    public String createResearchCycle(ResearchCycleContext cycle) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    CREATE (rc:ResearchCycle {id: $id, cycleNumber: $cycleNumber, status: $status, startedAt: $startedAt})
                    RETURN rc
                    """,
                    parameters(
                        "id", cycle.getId(),
                        "cycleNumber", cycle.getCycleNumber(),
                        "status", cycle.getStatus(),
                        "startedAt", cycle.getStartedAt()
                    ))
            );
        }
        return cycle.getId();
    }

    @Override
    public String createAgent(AgentContext agent) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    CREATE (a:Agent {id: $id, cycleId: $cycleId, role: $role, status: $status, createdAt: $createdAt})
                    RETURN a
                    """,
                    parameters(
                        "id", agent.getId(),
                        "cycleId", agent.getCycleId(),
                        "role", agent.getRole(),
                        "status", agent.getStatus(),
                        "createdAt", agent.getCreatedAt()
                    ))
            );
        }
        return agent.getId();
    }

    @Override
    public String createFinding(FindingContext finding) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    CREATE (f:Finding {id: $id, type: $type, source: $source, confidence: $confidence})
                    RETURN f
                    """,
                    parameters(
                        "id", finding.getId(),
                        "type", finding.getType(),
                        "source", finding.getSource(),
                        "confidence", finding.getConfidence()
                    ))
            );
        }
        return finding.getId();
    }

    @Override
    public String createSkepticChallenge(SkepticChallengeContext challenge) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    CREATE (sc:SkepticChallenge {id: $id, type: $type, severity: $severity, createdAt: $createdAt})
                    RETURN sc
                    """,
                    parameters(
                        "id", challenge.getId(),
                        "type", challenge.getType(),
                        "severity", challenge.getSeverity(),
                        "createdAt", challenge.getCreatedAt()
                    ))
            );
        }
        return challenge.getId();
    }

    @Override
    public String createVerifiedFact(VerifiedFactContext verifiedFact) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    CREATE (vf:VerifiedFact {id: $id, content: $content, confidence: $confidence, verifiedAt: $verifiedAt})
                    RETURN vf
                    """,
                    parameters(
                        "id", verifiedFact.getId(),
                        "content", verifiedFact.getContent(),
                        "confidence", verifiedFact.getConfidence(),
                        "verifiedAt", verifiedFact.getVerifiedAt()
                    ))
            );
        }
        return verifiedFact.getId();
    }

    @Override
    public void linkQueryToResearchCycle(String queryId, String cycleId) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (q:Query {id: $queryId}), (rc:ResearchCycle {id: $cycleId})
                    CREATE (q)-[:SPAWNS]->(rc)
                    """,
                    parameters("queryId", queryId, "cycleId", cycleId))
            );
        }
    }

    @Override
    public void linkResearchCycleToAgent(String cycleId, String agentId) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (rc:ResearchCycle {id: $cycleId}), (a:Agent {id: $agentId})
                    CREATE (rc)-[:INCLUDES]->(a)
                    """,
                    parameters("cycleId", cycleId, "agentId", agentId))
            );
        }
    }

    @Override
    public void linkResearchCycleToSkepticChallenge(String cycleId, String challengeId) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (rc:ResearchCycle {id: $cycleId}), (sc:SkepticChallenge {id: $challengeId})
                    CREATE (rc)-[:INCLUDES]->(sc)
                    """,
                    parameters("cycleId", cycleId, "challengeId", challengeId))
            );
        }
    }

    @Override
    public void linkResearchCycleToVerifiedFact(String cycleId, String verifiedFactId) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (rc:ResearchCycle {id: $cycleId}), (vf:VerifiedFact {id: $verifiedFactId})
                    CREATE (rc)-[:PRODUCES]->(vf)
                    """,
                    parameters("cycleId", cycleId, "verifiedFactId", verifiedFactId))
            );
        }
    }

    @Override
    public void linkFindingToVerifiedFact(String findingId, String verifiedFactId) {
        try (Session session = driver.session()) {
            session.executeWrite(tx ->
                tx.run("""
                    MATCH (f:Finding {id: $findingId}), (vf:VerifiedFact {id: $verifiedFactId})
                    CREATE (f)-[:VERIFIED_AS]->(vf)
                    """,
                    parameters("findingId", findingId, "verifiedFactId", verifiedFactId))
            );
        }
    }

    @Override
    public List<FindingContext> findingsByCycleId(String cycleId) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = """
                    MATCH (rc:ResearchCycle {id: $cycleId})-[:DISCOVERED_BY]->(f:Finding)
                    RETURN f.id, f.type, f.source, f.confidence
                    """;
                Result result = tx.run(cypher, parameters("cycleId", cycleId));

                List<FindingContext> findings = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    FindingContext finding = new FindingContext();
                    finding.setId(record.get("f.id").asString());
                    finding.setType(record.get("f.type").asString());
                    finding.setSource(record.get("f.source").asString());
                    finding.setConfidence(record.get("f.confidence").asDouble());
                    findings.add(finding);
                }
                return findings;
            });
        }
    }
}

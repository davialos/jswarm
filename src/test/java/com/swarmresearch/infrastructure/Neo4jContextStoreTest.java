package com.swarmresearch.infrastructure;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.testcontainers.containers.Neo4jContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.swarmresearch.domain.context.*;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
public class Neo4jContextStoreTest {

    @Container
    static Neo4jContainer<?> neo4j = new Neo4jContainer<>("neo4j:5.24")
        .withAdminPassword("test-password");

    private static Driver driver;
    private Neo4jContextStore contextStore;

    @BeforeAll
    static void setupAll() {
        String uri = neo4j.getBoltUrl();
        driver = GraphDatabase.driver(uri, AuthTokens.basic("neo4j", "test-password"));
    }

    @BeforeEach
    void setup() {
        // Clear database before each test
        try (var session = driver.session()) {
            session.executeWrite(tx -> {
                tx.run("MATCH (n) DETACH DELETE n");
                return null;
            });
        }
        contextStore = new Neo4jContextStoreImpl(driver);
    }

    // ==================== QUERY TESTS ====================

    @Test
    void testCreateQuery() {
        QueryContext query = contextStore.createQuery("AI Safety Risks");
        assertNotNull(query.getId());
        assertEquals("AI Safety Risks", query.getText());
        assertEquals("ACTIVE", query.getStatus());
    }

    @Test
    void testGetQuery() {
        QueryContext created = contextStore.createQuery("Test Query");
        Optional<QueryContext> retrieved = contextStore.getQuery(created.getId());

        assertTrue(retrieved.isPresent());
        assertEquals("Test Query", retrieved.get().getText());
        assertEquals("ACTIVE", retrieved.get().getStatus());
    }

    @Test
    void testGetAllQueries() {
        contextStore.createQuery("Query 1");
        contextStore.createQuery("Query 2");
        contextStore.createQuery("Query 3");

        List<QueryContext> all = contextStore.getAllQueries();
        assertEquals(3, all.size());
    }

    @Test
    void testUpdateQueryStatus() {
        QueryContext query = contextStore.createQuery("Test");
        contextStore.updateQueryStatus(query.getId(), "COMPLETE");

        Optional<QueryContext> updated = contextStore.getQuery(query.getId());
        assertTrue(updated.isPresent());
        assertEquals("COMPLETE", updated.get().getStatus());
    }

    // ==================== RESEARCH CYCLE TESTS ====================

    @Test
    void testCreateResearchCycle() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());

        assertNotNull(cycle.getId());
        assertEquals(query.getId(), cycle.getQueryId());
        assertEquals("IN_PROGRESS", cycle.getStatus());
    }

    @Test
    void testGetResearchCycle() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext created = contextStore.createResearchCycle(query.getId());

        Optional<ResearchCycleContext> retrieved = contextStore.getResearchCycle(created.getId());
        assertTrue(retrieved.isPresent());
        assertEquals(query.getId(), retrieved.get().getQueryId());
    }

    @Test
    void testGetCyclesByQuery() {
        QueryContext query = contextStore.createQuery("Test Query");
        contextStore.createResearchCycle(query.getId());
        contextStore.createResearchCycle(query.getId());

        List<ResearchCycleContext> cycles = contextStore.getCyclesByQuery(query.getId());
        assertEquals(2, cycles.size());
    }

    // ==================== AGENT TESTS ====================

    @Test
    void testCreateAgent() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Prospector-Academic-001", "PROSPECTOR");

        assertNotNull(agent.getId());
        assertEquals("Prospector-Academic-001", agent.getName());
        assertEquals("PROSPECTOR", agent.getRole());
        assertEquals("PENDING", agent.getStatus());
    }

    @Test
    void testGetAgent() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext created = contextStore.createAgent(cycle.getId(), "Test Agent", "SKEPTIC");

        Optional<AgentContext> retrieved = contextStore.getAgent(created.getId());
        assertTrue(retrieved.isPresent());
        assertEquals("Test Agent", retrieved.get().getName());
    }

    @Test
    void testGetAgentsByCycle() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        contextStore.createAgent(cycle.getId(), "Agent 1", "PROSPECTOR");
        contextStore.createAgent(cycle.getId(), "Agent 2", "PROSPECTOR");

        List<AgentContext> agents = contextStore.getAgentsByCycle(cycle.getId());
        assertEquals(2, agents.size());
    }

    @Test
    void testUpdateAgentStatus() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");

        contextStore.updateAgentStatus(agent.getId(), "ACTIVE");

        Optional<AgentContext> updated = contextStore.getAgent(agent.getId());
        assertTrue(updated.isPresent());
        assertEquals("ACTIVE", updated.get().getStatus());
    }

    // ==================== FINDING TESTS ====================

    @Test
    void testCreateFinding() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");

        FindingContext finding = contextStore.createFinding(agent.getId(), "AI is dangerous", "FACT", "https://example.com", 0.85);

        assertNotNull(finding.getId());
        assertEquals("AI is dangerous", finding.getContent());
        assertEquals("FACT", finding.getType());
        assertEquals(0.85, finding.getConfidence());
    }

    @Test
    void testGetFinding() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");
        FindingContext created = contextStore.createFinding(agent.getId(), "Test Finding", "FACT", "https://example.com", 0.9);

        Optional<FindingContext> retrieved = contextStore.getFinding(created.getId());
        assertTrue(retrieved.isPresent());
        assertEquals("Test Finding", retrieved.get().getContent());
    }

    @Test
    void testGetFindingsByAgent() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");

        contextStore.createFinding(agent.getId(), "Finding 1", "FACT", "url1", 0.8);
        contextStore.createFinding(agent.getId(), "Finding 2", "OPINION", "url2", 0.7);

        List<FindingContext> findings = contextStore.getFindingsByAgent(agent.getId());
        assertEquals(2, findings.size());
    }

    @Test
    void testGetFindingsByType() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");

        contextStore.createFinding(agent.getId(), "Finding 1", "FACT", "url1", 0.8);
        contextStore.createFinding(agent.getId(), "Finding 2", "FACT", "url2", 0.7);
        contextStore.createFinding(agent.getId(), "Finding 3", "OPINION", "url3", 0.6);

        List<FindingContext> facts = contextStore.getFindingsByType("FACT");
        assertEquals(2, facts.size());
    }

    // ==================== SKEPTIC CHALLENGE TESTS ====================

    @Test
    void testCreateChallenge() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");
        FindingContext finding = contextStore.createFinding(agent.getId(), "Test Finding", "FACT", "url", 0.8);

        SkepticChallengeContext challenge = contextStore.createChallenge(
            finding.getId(), "Skeptic-001", "HALLUCINATION", "No evidence found", 4
        );

        assertNotNull(challenge.getId());
        assertEquals("HALLUCINATION", challenge.getType());
        assertEquals(4, challenge.getSeverity());
    }

    @Test
    void testGetChallengesByFinding() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");
        FindingContext finding = contextStore.createFinding(agent.getId(), "Test Finding", "FACT", "url", 0.8);

        contextStore.createChallenge(finding.getId(), "Skeptic-001", "HALLUCINATION", "Challenge 1", 3);
        contextStore.createChallenge(finding.getId(), "Skeptic-002", "BIAS", "Challenge 2", 2);

        List<SkepticChallengeContext> challenges = contextStore.getChallengesByFinding(finding.getId());
        assertEquals(2, challenges.size());
    }

    // ==================== VERIFIED FACT TESTS ====================

    @Test
    void testCreateVerifiedFact() {
        List<String> evidenceIds = List.of("finding-1", "finding-2");
        VerifiedFactContext fact = contextStore.createVerifiedFact(
            "AI safety is important", evidenceIds, 0.9, "Expert reviewed"
        );

        assertNotNull(fact.getId());
        assertEquals("AI safety is important", fact.getContent());
        assertEquals(0.9, fact.getConfidence());
        assertEquals(2, fact.getEvidenceIds().size());
    }

    @Test
    void testGetVerifiedFactsByCycle() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");
        FindingContext finding1 = contextStore.createFinding(agent.getId(), "Finding 1", "FACT", "url1", 0.8);
        FindingContext finding2 = contextStore.createFinding(agent.getId(), "Finding 2", "FACT", "url2", 0.7);

        List<String> evidenceIds = List.of(finding1.getId(), finding2.getId());
        VerifiedFactContext fact = contextStore.createVerifiedFact("Verified claim", evidenceIds, 0.9, "Verified");

        // Link findings as verified
        contextStore.linkFindingAsVerified(finding1.getId(), fact.getId());
        contextStore.linkFindingAsVerified(finding2.getId(), fact.getId());

        List<VerifiedFactContext> facts = contextStore.getVerifiedFactsByCycle(cycle.getId());
        assertEquals(1, facts.size());
    }

    // ==================== RELATIONSHIP TESTS ====================

    @Test
    void testLinkFindingToChallenge() {
        QueryContext query = contextStore.createQuery("Test Query");
        ResearchCycleContext cycle = contextStore.createResearchCycle(query.getId());
        AgentContext agent = contextStore.createAgent(cycle.getId(), "Test Agent", "PROSPECTOR");
        FindingContext finding = contextStore.createFinding(agent.getId(), "Test Finding", "FACT", "url", 0.8);
        SkepticChallengeContext challenge = contextStore.createChallenge(finding.getId(), "Skeptic-001", "HALLUCINATION", "Challenge", 3);

        contextStore.linkFindingToChallenge(finding.getId(), challenge.getId());

        List<SkepticChallengeContext> challenges = contextStore.getChallengesByFinding(finding.getId());
        assertEquals(1, challenges.size());
    }

    // ==================== GRAPHRAG TESTS ====================

    @Test
    void testFindRelatedFindings() {
        QueryContext query1 = contextStore.createQuery("Query 1");
        QueryContext query2 = contextStore.createQuery("Query 2");

        ResearchCycleContext cycle1 = contextStore.createResearchCycle(query1.getId());
        ResearchCycleContext cycle2 = contextStore.createResearchCycle(query2.getId());

        AgentContext agent1 = contextStore.createAgent(cycle1.getId(), "Agent 1", "PROSPECTOR");
        AgentContext agent2 = contextStore.createAgent(cycle2.getId(), "Agent 2", "PROSPECTOR");

        contextStore.createFinding(agent1.getId(), "AI safety is important", "FACT", "url1", 0.8);
        contextStore.createFinding(agent2.getId(), "AI safety risks", "FACT", "url2", 0.7);

        List<FindingContext> related = contextStore.findRelatedFindings("AI safety", cycle2.getId(), 10);
        assertTrue(related.size() > 0);
    }
}

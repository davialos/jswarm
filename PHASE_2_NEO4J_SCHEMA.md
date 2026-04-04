# PHASE 2: NEO4J SCHEMA DESIGN & CONTEXT STORE

**Objective**: Design knowledge graph schema; implement `Neo4jContextStore` for CRUD operations  
**Estimated Time**: 5–7 days  
**Depends On**: Phase 1  
**Blocks**: Phases 3–8  
**Status**: ⬜ NOT STARTED

---

## ✅ CHECKLIST

- [ ] Define Neo4j schema (Cypher nodes, relationships, indexes)
- [ ] Create `Neo4jContextStore` interface
- [ ] Implement CRUD operations for each entity type
- [ ] Implement GraphRAG lookup (entity linking)
- [ ] Write integration tests with Testcontainers
- [ ] Verify schema performance (queries < 100ms)

---

## 📋 NEO4J SCHEMA DEFINITION

### **Node Types & Properties**

**Query Node**
```cypher
(:Query {
    id: UUID,                  -- Primary key
    text: String,              -- User query
    createdAt: DateTime,
    status: String             -- ACTIVE | COMPLETE | FAILED
})
```

**ResearchCycle Node**
```cypher
(:ResearchCycle {
    id: UUID,
    cycleNumber: Int,          -- 1st iteration, 2nd iteration, etc.
    status: String,            -- IN_PROGRESS | COMPLETE | FAILED
    startedAt: DateTime,
    completedAt: DateTime
})
```

**Agent Node**
```cypher
(:Agent {
    id: UUID,
    name: String,              -- "Prospector-Academic-001"
    role: String,              -- PROSPECTOR | SKEPTIC | ORCHESTRATOR
    status: String,            -- PENDING | ACTIVE | COMPLETE | FAILED | TIMEOUT
    cycleId: String,           -- Reference to ResearchCycle (denormalized for query speed)
    createdAt: DateTime
})
```

**Finding Node**
```cypher
(:Finding {
    id: UUID,
    type: String,              -- ENTITY | FACT | REFERENCE | OPINION
    content: String,           -- The finding text (may be large)
    source: String,            -- URL, paper ID, etc.
    confidence: Float,         -- 0.0–1.0
    createdAt: DateTime,
    agentId: String            -- Which agent discovered it
})
```

**SkepticChallenge Node**
```cypher
(:SkepticChallenge {
    id: UUID,
    type: String,              -- HALLUCINATION | INCONSISTENCY | MISSING_CITATION | OVERCLAIM | BIAS
    content: String,           -- The critique text
    severity: Int,             -- 1–5 (5 = critical)
    skepticAgentId: String,    -- Which skeptic found it
    createdAt: DateTime
})
```

**VerifiedFact Node**
```cypher
(:VerifiedFact {
    id: UUID,
    content: String,           -- The final verified claim
    evidenceIds: [String],     -- Array of Finding IDs that support it
    verifiedAt: DateTime,
    confidence: Float,
    reviewerNotes: String      -- Human context (optional)
})
```

### **Relationships**

```cypher
Query -[SPAWNS]-> ResearchCycle
ResearchCycle -[INCLUDES]-> Agent
Agent -[DISCOVERS]-> Finding
Finding -[CHALLENGED_BY]-> SkepticChallenge
Finding -[VERIFIED_AS]-> VerifiedFact
Finding -[LINKS_TO]-> Finding            -- Entity linking (GraphRAG)
VerifiedFact -[ENRICHED_BY]-> VerifiedFact  -- Long-term linking
```

### **Indexes** (for performance)

```cypher
-- Performance indexes
CREATE INDEX idx_agent_cycleId ON :Agent(cycleId);
CREATE INDEX idx_finding_agentId ON :Finding(agentId);
CREATE INDEX idx_finding_type ON :Finding(type);
CREATE INDEX idx_finding_confidence ON :Finding(confidence);
CREATE INDEX idx_query_status ON :Query(status);
CREATE INDEX idx_cycle_status ON :ResearchCycle(status);
```

### **Schema Initialization Script**

**File**: `src/main/resources/neo4j-schema.cypher`

```cypher
-- Initialize Neo4j schema for Swarm-of-Swarms research engine
-- Run once at startup or via admin panel

-- Constraints (unique identifiers)
CREATE CONSTRAINT unique_query_id IF NOT EXISTS FOR (q:Query) REQUIRE q.id IS UNIQUE;
CREATE CONSTRAINT unique_cycle_id IF NOT EXISTS FOR (c:ResearchCycle) REQUIRE c.id IS UNIQUE;
CREATE CONSTRAINT unique_agent_id IF NOT EXISTS FOR (a:Agent) REQUIRE a.id IS UNIQUE;
CREATE CONSTRAINT unique_finding_id IF NOT EXISTS FOR (f:Finding) REQUIRE f.id IS UNIQUE;
CREATE CONSTRAINT unique_challenge_id IF NOT EXISTS FOR (s:SkepticChallenge) REQUIRE s.id IS UNIQUE;
CREATE CONSTRAINT unique_verified_fact_id IF NOT EXISTS FOR (v:VerifiedFact) REQUIRE v.id IS UNIQUE;

-- Indexes (performance)
CREATE INDEX idx_agent_cycleId IF NOT EXISTS ON :Agent(cycleId);
CREATE INDEX idx_finding_agentId IF NOT EXISTS ON :Finding(agentId);
CREATE INDEX idx_finding_type IF NOT EXISTS ON :Finding(type);
CREATE INDEX idx_finding_confidence IF NOT EXISTS ON :Finding(confidence);
CREATE INDEX idx_query_status IF NOT EXISTS ON :Query(status);
CREATE INDEX idx_cycle_status IF NOT EXISTS ON :ResearchCycle(status);

-- Log schema creation
RETURN "Schema initialized successfully" as message;
```

---

## 🧠 CONTEXT STORE IMPLEMENTATION

### **Interface & DTO Classes**

**File**: `src/main/java/com/swarmresearch/infrastructure/Neo4jContextStore.java`

```java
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
}
```

### **DTO Classes**

**File**: `src/main/java/com/swarmresearch/domain/context/QueryContext.java`

```java
package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class QueryContext {
    private String id;
    private String text;
    private LocalDateTime createdAt;
    private String status;  // ACTIVE, COMPLETE, FAILED
}
```

Similar classes for: `ResearchCycleContext`, `AgentContext`, `FindingContext`, `SkepticChallengeContext`, `VerifiedFactContext`

### **Implementation Example**

**File**: `src/main/java/com/swarmresearch/infrastructure/Neo4jContextStoreImpl.java`

```java
package com.swarmresearch.infrastructure;

import org.neo4j.driver.*;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class Neo4jContextStoreImpl implements Neo4jContextStore {
    
    private final Driver driver;
    
    public Neo4jContextStoreImpl(Driver driver) {
        this.driver = driver;
    }
    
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
    public List<FindingContext> findRelatedFindings(String entityContent, String excludeCycleId, int limit) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                String cypher = """
                    MATCH (f:Finding) 
                    WHERE f.content CONTAINS $entity
                    AND NOT EXISTS((rc:ResearchCycle {id: $excludeCycleId})-[:INCLUDES]->(a:Agent)-[:DISCOVERS]->(f))
                    RETURN f.id, f.content, f.type, f.confidence
                    ORDER BY f.createdAt DESC
                    LIMIT $limit
                    """;
                
                Result result = tx.run(cypher, 
                    parameters("entity", entityContent, "excludeCycleId", excludeCycleId, "limit", limit)
                );
                
                List<FindingContext> findings = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    findings.add(new FindingContext(
                        record.get("f.id").asString(),
                        record.get("f.content").asString(),
                        record.get("f.type").asString(),
                        "",
                        record.get("f.confidence").asDouble()
                    ));
                }
                return findings;
            });
        }
    }
    
    // Additional methods follow same pattern...
}
```

---

## 🧪 INTEGRATION TESTS

**File**: `src/test/java/com/swarmresearch/infrastructure/Neo4jContextStoreTest.java`

```java
package com.swarmresearch.infrastructure;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.Neo4jContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
public class Neo4jContextStoreTest {
    
    @Container
    static Neo4jContainer<?> neo4j = new Neo4jContainer<>("neo4j:5.24")
        .withAdminPassword("test-password");
    
    private Neo4jContextStore contextStore;
    
    @BeforeAll
    static void setupAll() {
        neo4j.start();
        // Initialize schema
    }
    
    @Test
    void testCreateAndRetrieveQuery() {
        QueryContext query = contextStore.createQuery("AI Safety Risks");
        assertNotNull(query.getId());
        assertEquals("AI Safety Risks", query.getText());
        
        Optional<QueryContext> retrieved = contextStore.getQuery(query.getId());
        assertTrue(retrieved.isPresent());
    }
    
    @Test
    void testGraphRAGLookup() {
        // Create findings with entity mentions
        // Query for related findings
        // Verify correct entities linked
    }
}
```

---

## ✅ VERIFICATION STEPS

1. **Run Neo4j schema script**
   ```bash
   # Via Neo4j Browser or API
   cypher /path/to/neo4j-schema.cypher
   ```

2. **Verify constraints and indexes**
   ```cypher
   SHOW CONSTRAINTS;
   SHOW INDEXES;
   ```

3. **Run integration tests**
   ```bash
   mvn test -Dtest=Neo4jContextStoreTest
   ```

4. **Manual CRUD test**
   ```cypher
   -- Create test query
   CREATE (q:Query {id: "test-1", text: "Test Query", createdAt: datetime(), status: "ACTIVE"});
   
   -- Verify creation
   MATCH (q:Query {id: "test-1"}) RETURN q;
   ```

---

## 🎯 SUCCESS CRITERIA

- [ ] Neo4j schema initializes without errors
- [ ] All constraints and indexes created
- [ ] `Neo4jContextStore` interface defined
- [ ] All CRUD methods implemented
- [ ] GraphRAG lookup working
- [ ] Integration tests passing
- [ ] Query performance < 100ms

---

## 🚀 NEXT PHASE

Once Phase 2 is complete, proceed to **[PHASE_3_AGENT_ROLES.md](PHASE_3_AGENT_ROLES.md)**

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________

// Neo4j Schema Definition for Swarm Research
// This file contains the Cypher queries to initialize the graph schema

// Create constraints and indexes
CREATE CONSTRAINT IF NOT EXISTS FOR (q:Query) REQUIRE q.id IS UNIQUE;
CREATE CONSTRAINT IF NOT EXISTS FOR (rc:ResearchCycle) REQUIRE rc.id IS UNIQUE;
CREATE CONSTRAINT IF NOT EXISTS FOR (a:Agent) REQUIRE a.id IS UNIQUE;
CREATE CONSTRAINT IF NOT EXISTS FOR (f:Finding) REQUIRE f.id IS UNIQUE;
CREATE CONSTRAINT IF NOT EXISTS FOR (v:VerifiedFact) REQUIRE v.id IS UNIQUE;
CREATE CONSTRAINT IF NOT EXISTS FOR (sc:SkepticChallenge) REQUIRE sc.id IS UNIQUE;

// Create indexes for performance
CREATE INDEX IF NOT EXISTS FOR (q:Query) ON (q.createdAt);
CREATE INDEX IF NOT EXISTS FOR (f:Finding) ON (f.score);
CREATE INDEX IF NOT EXISTS FOR (v:VerifiedFact) ON (v.verificationScore);

// Node Types:
// Query - Initial research request
// ResearchCycle - A cycle of prospector research
// Agent - Individual prospector or skeptic agent
// Finding - Fact discovered by a prospector
// SkepticChallenge - Challenge raised by a skeptic
// VerifiedFact - Fact verified after skeptic challenge

// Relationship Types:
// SPAWNS - Query spawns ResearchCycle, ResearchCycle spawns Agent
// INCLUDES - ResearchCycle includes Finding
// DISCOVERS - Agent discovers Finding
// CHALLENGED_BY - Finding challenged by SkepticChallenge
// VERIFIED_AS - Finding verified as VerifiedFact
// LINKS_TO - Entity linking for semantic relationships

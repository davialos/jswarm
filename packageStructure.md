## 📦 PACKAGE STRUCTURE (By Phase)

```
src/main/java/com/swarmresearch/
│
├── SwarmApplication.java .............. Phase 1
│
├── infrastructure/
│   ├── Neo4jContextStore.java ......... Phase 2
│   ├── Neo4jContextStoreImpl.java ...... Phase 2
│   └── config/Neo4jConfig.java ........ Phase 1
│
├── domain/
│   ├── context/ ........................ Phase 2
│   │   ├── QueryContext.java
│   │   ├── ResearchCycleContext.java
│   │   ├── AgentContext.java
│   │   ├── FindingContext.java
│   │   └── SkepticChallengeContext.java
│   │
│   └── enums/
│       ├── AgentRole.java ............. Phase 3
│       ├── AgentStatus.java ........... Phase 3
│       └── ChallengeType.java ......... Phase 3
│
├── agent/
│   ├── PromptLoader.java .............. Phase 3
│   ├── AgentPromptProvider.java ........ Phase 3
│   └── model/
│       ├── LLMCallResult.java ......... Phase 5
│
├── concurrency/
│   ├── VirtualThreadExecutorFactory.java Phase 5
│   ├── ParallelAgentExecutor.java ..... Phase 5
│   └── model/AgentExecutionContext.java Phase 5
│
├── llm/
│   ├── LLMProvider.java (interface) .. Phase 5
│   ├── OpenAILLMProvider.java ......... Phase 5
│   └── MockLLMProvider.java ........... Phase 5 (testing)
│
├── orchestration/
│   ├── SwarmState.java ................ Phase 4
│   ├── SwarmOrchestrator.java ......... Phase 4
│   ├── node/ ........................... Phase 4
│   │   ├── DynamicDiversificationNode.java
│   │   ├── ProspectorSwarmNode.java
│   │   ├── OrchestratorNode.java
│   │   ├── DevilsAdvocateNode.java
│   │   ├── VerificationDecisionNode.java
│   │   ├── VerifyNode.java
│   │   ├── HumanReviewNode.java
│   │   └── RetryResearchNode.java
│   └── router/ ......................... Phase 4
│       └── EdgeRouter.java
│
├── streaming/
│   ├── SwarmEvent.java ................ Phase 6
│   ├── SwarmEventBus.java ............. Phase 6
│   └── model/
│       ├── EventType.java ............. Phase 6
│       └── HumanReviewState.java ...... Phase 6
│
├── api/
│   ├── SwarmController.java ........... Phase 6
│   ├── model/ .......................... Phase 6
│   │   ├── StartResearchRequest.java
│   │   ├── HumanReviewDecision.java
│   │   └── HumanReviewResponse.java
│
└── util/
    ├── JsonUtils.java
    └── Neo4jQueryBuilder.java

src/main/resources/
├── application.yml ..................... Phase 1
├── prompts/ ............................ Phase 3
│   ├── prospector-academic.txt
│   ├── prospector-social.txt
│   ├── prospector-technical.txt
│   └── skeptic-logical.txt
│
├── neo4j-schema.cypher ................. Phase 2
│
└── static/ ............................. Phase 7
    ├── index.html
    ├── styles.css
    └── app.js
```
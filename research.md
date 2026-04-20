Role: Senior Software Architect (Java, AI Agents, Graph Databases).

Task: Develop a "Swarm-of-Swarms" Deep Research Workflow using LangGraph4j, Neo4j, and Java 21 Virtual Threads, webflux, and Spring with simple ui to see swarn status live.

1. Core Architecture: The "Swarm" Pattern

Implement a StateGraph in LangGraph4j where nodes are not just single agents, but entry points to sub-swarms.

Dynamic Diversification Node: Upon receiving a user query, this node must spawn multiple "Prospector" agents. Use prompt-tuning techniques (e.g., varying the "Persona" or "Search Angle") for each sub-agent to ensure a diverse range of data (financial, technical, social, etc.) is gathered.

Knowledge Linking Node: Store the gathered entities and findings in Neo4j as a Knowledge Graph. Every research cycle should involve a GraphRAG lookup to check if current findings link to previous long-term context stored in the DB.

2. The Adversarial Verification Loop

Orchestrator Node: Consolidates the outputs from the multi-agent research swarm into a single draft.

DevilsAdvocator Swarm: Once the draft is ready, hand off to a DevilsAdvocator. This agent must spawn its own sub-swarm of "Skeptic" agents, each assigned to find a specific loophole: Hallucinations, Logical Inconsistencies, or Missing Citations.

Conditional Routing: If the DevilsAdvocator flags a "Fail" (score below threshold), route the state to two destinations:

Back-to-Research: A retry loop with the advocator’s comments.

Human-in-the-Loop (HITL): Use LangGraph4j's interrupt() or interrupt_before to pause the thread and create a task for a human reviewer to see why it was discarded.

3. Technical Stack & Execution

Concurrency: Use a newVirtualThreadPerTaskExecutor() to handle the agent swarms. Every agent handoff or parallel search should run on a Virtual Thread to maximize throughput without blocking.

Real-time Observability: Use Spring WebFlux to expose an EventStream (SSE). Create a simple UI model that streams agent status (e.g., Agent-A: ACTIVE - Gathering Data, Agent-B: IDLE).

Neo4j Integration: Design a Neo4jContextStore that keeps the AgentState lightweight by offloading heavy research text/relationships to the graph database, passing only Node IDs in the LangGraph4j state.

Deliverables: Provide the StateGraph definition, the NodeAction logic for the sub-swarms, the Neo4j schema for context linking, and the WebFlux controller for live status streaming.

Strategic Brainstorm: Why this works
1. The "Lightweight State" Strategy
By moving "Long Context" to Neo4j, you prevent the LangGraph4j state from becoming a massive, token-heavy JSON object. The graph state acts as a Pointer Ledger, while Neo4j acts as the Information Warehouse. This is critical for 2026-level deep research where the data might span thousands of pages.

2. Virtual Threads (Project Loom) + WebFlux
In Java, running 50 agents in a swarm would traditionally crash your memory or block your thread pool.

Virtual Threads allow the agents to wait for API responses (like search or LLM generation) without consuming OS resources.

WebFlux is perfect for the UI because it allows you to push "Agent Start" and "Agent Finish" events to your browser in real-time without the overhead of refreshing.

3. Diverse Data Gathering (Sub-Swarming)
Instead of one "Search Agent," your coding agent will implement a logic where one search is broken into 5:

Agent 1: "Look for official government reports on [Topic]."

Agent 2: "Search social media for public sentiment on [Topic]."

Agent 3: "Find academic papers on [Topic]."
This ensures your research is three-dimensional rather than just a summary of the first three Google results.


focus first on the Neo4j Schema.
refine the specific roles for the sub-agents.
Keep system prompts for agents in seperate files outside java files in resources.
Use google search engine for web search
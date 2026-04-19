package com.swarmresearch.concurrency;

import com.swarmresearch.agent.AgentRole;
import com.swarmresearch.agent.AgentPromptProvider;
import com.swarmresearch.domain.context.FindingContext;
import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.llm.LLMCallResult;
import com.swarmresearch.llm.LLMProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParallelAgentExecutor {

    private final VirtualThreadExecutorFactory executorFactory;
    private final LLMProvider llmProvider;
    private final AgentPromptProvider promptProvider;
    private final Neo4jContextStore contextStore;

    public List<FindingContext> runAgentsInParallel(
        List<String> agentIds,
        AgentRole role,
        Map<String, String> promptVariables) {

        ExecutorService executor = executorFactory.createVirtualThreadExecutor();
        List<Future<FindingContext>> futures = new ArrayList<>();

        try {
            log.info("Starting parallel execution of {} agents with role {}", agentIds.size(), role.name());

            // Submit all agents for execution
            for (String agentId : agentIds) {
                futures.add(executor.submit(() ->
                    runSingleAgent(agentId, role, promptVariables)
                ));
            }

            // Collect results with timeout
            List<FindingContext> results = new ArrayList<>();
            for (int i = 0; i < futures.size(); i++) {
                String agentId = agentIds.get(i);
                try {
                    // 30s LLM timeout + 5s buffer = 35s per agent
                    FindingContext result = futures.get(i).get(35, TimeUnit.SECONDS);
                    results.add(result);
                    log.info("Agent {} completed successfully", agentId);
                } catch (TimeoutException e) {
                    log.warn("Agent {} timed out after 35s", agentId);
                    results.add(FindingContext.timeout(agentId));
                    futures.get(i).cancel(true);
                } catch (Exception e) {
                    log.error("Agent {} execution failed: {}", agentId, e.getMessage());
                    results.add(FindingContext.error(agentId, e.getMessage()));
                }
            }

            log.info("Parallel execution completed. {} agents successful, {} failed/timeout",
                results.stream().filter(f -> !f.isErrored() && !f.isTimedOut()).count(),
                results.stream().filter(f -> f.isErrored() || f.isTimedOut()).count());

            return results;

        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                    log.warn("Executor did not terminate gracefully, forcing shutdown");
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                log.warn("Interrupted waiting for executor shutdown");
                executor.shutdownNow();
            }
        }
    }

    private FindingContext runSingleAgent(
        String agentId,
        AgentRole role,
        Map<String, String> promptVariables) {

        try {
            log.debug("Starting agent {} with role {}", agentId, role.name());

            // Get specialized prompt for the agent role
            String systemPrompt = promptProvider.getSystemPrompt(role, promptVariables);
            String userMessage = promptVariables.getOrDefault("query", "");

            // Call LLM with 30s timeout
            LLMCallResult llmResult = llmProvider.callLLM(systemPrompt, userMessage, 30);

            if (!llmResult.isSuccess()) {
                log.warn("Agent {} LLM call failed: {}", agentId, llmResult.getError());
                return FindingContext.error(agentId, llmResult.getError());
            }

            // Parse findings from LLM response and create Finding context
            FindingContext finding = new FindingContext();
            finding.setId(UUID.randomUUID().toString());
            finding.setAgentId(agentId);
            finding.setContent(llmResult.getContent());
            finding.setType(role.name().startsWith("PROSPECTOR") ? "FINDING" : "CHALLENGE");
            finding.setSource("LLM-" + role.name());
            finding.setConfidence(0.85);  // Default confidence for LLM responses

            log.info("Agent {} produced finding with {} tokens in {}ms",
                agentId, llmResult.getTokensUsed(), llmResult.getExecutionTimeMs());

            return finding;

        } catch (IOException e) {
            log.error("Agent {} IO error during LLM call", agentId, e);
            return FindingContext.error(agentId, "IO error: " + e.getMessage());
        } catch (Exception e) {
            log.error("Agent {} execution failed", agentId, e);
            return FindingContext.error(agentId, e.getMessage());
        }
    }
}

package com.swarmresearch.agent;

import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AgentPromptProvider {
    private final PromptLoader promptLoader;

    public String getSystemPrompt(AgentRole role, Map<String, String> variables) throws IOException {
        return promptLoader.loadPromptWithVariables(role, variables);
    }

    public String getSystemPrompt(AgentRole role) throws IOException {
        return promptLoader.loadPrompt(role);
    }

    public String getProspectorPrompt(AgentRole role, String query, String previousFindings) throws IOException {
        return getSystemPrompt(role, Map.of(
            "query", query,
            "previousFindings", previousFindings
        ));
    }

    public String getSkepticPrompt(String draft, String findings) throws IOException {
        return getSystemPrompt(AgentRole.SKEPTIC_LOGICAL, Map.of(
            "draft", draft,
            "findings", findings
        ));
    }
}

package com.swarmresearch.agent;

import org.springframework.stereotype.Component;
import org.springframework.core.io.ClassPathResource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Component
public class PromptLoader {
    private final Map<String, String> promptCache = new HashMap<>();

    public String loadPrompt(AgentRole role) throws IOException {
        String fileName = role.getPromptFileName();

        // Check cache
        if (promptCache.containsKey(fileName)) {
            return promptCache.get(fileName);
        }

        // Load from resources
        String resourcePath = "prompts/" + fileName;
        ClassPathResource resource = new ClassPathResource(resourcePath);
        String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        // Cache
        promptCache.put(fileName, content);

        return content;
    }

    public String loadPromptWithVariables(AgentRole role, Map<String, String> variables) throws IOException {
        String prompt = loadPrompt(role);

        // Replace template variables: {key} → value
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue());
        }

        return prompt;
    }
}

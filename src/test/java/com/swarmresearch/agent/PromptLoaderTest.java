package com.swarmresearch.agent;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class PromptLoaderTest {

    @Autowired
    private PromptLoader promptLoader;

    @Autowired
    private AgentPromptProvider promptProvider;

    @Test
    void testLoadPrompt() throws IOException {
        String prompt = promptLoader.loadPrompt(AgentRole.PROSPECTOR_ACADEMIC);
        assertNotNull(prompt);
        assertTrue(prompt.contains("ROLE: PROSPECTOR-ACADEMIC"));
        assertTrue(prompt.contains("OUTPUT FORMAT"));
    }

    @Test
    void testLoadAllPrompts() throws IOException {
        for (AgentRole role : AgentRole.values()) {
            String prompt = promptLoader.loadPrompt(role);
            assertNotNull(prompt);
            assertFalse(prompt.isEmpty());
            assertTrue(prompt.contains("ROLE:"));
            assertTrue(prompt.contains("OUTPUT FORMAT"));
        }
    }

    @Test
    void testLoadPromptWithVariables() throws IOException {
        Map<String, String> variables = Map.of(
            "query", "AI Safety Risks",
            "previousFindings", "Finding 1, Finding 2"
        );

        String prompt = promptLoader.loadPromptWithVariables(
            AgentRole.PROSPECTOR_ACADEMIC,
            variables
        );

        assertTrue(prompt.contains("AI Safety Risks"));
        assertTrue(prompt.contains("Finding 1, Finding 2"));
        assertFalse(prompt.contains("{query}"));
        assertFalse(prompt.contains("{previousFindings}"));
    }

    @Test
    void testPromptCaching() throws IOException {
        String prompt1 = promptLoader.loadPrompt(AgentRole.PROSPECTOR_ACADEMIC);
        String prompt2 = promptLoader.loadPrompt(AgentRole.PROSPECTOR_ACADEMIC);

        assertSame(prompt1, prompt2);
    }

    @Test
    void testProspectorPromptProvider() throws IOException {
        String prompt = promptProvider.getProspectorPrompt(
            AgentRole.PROSPECTOR_TECHNICAL,
            "Machine Learning",
            "Previous findings"
        );

        assertTrue(prompt.contains("Machine Learning"));
        assertTrue(prompt.contains("Previous findings"));
        assertTrue(prompt.contains("PROSPECTOR-TECHNICAL"));
    }

    @Test
    void testSkepticPromptProvider() throws IOException {
        String draft = "This is a research draft";
        String findings = "Finding 1, Finding 2";

        String prompt = promptProvider.getSkepticPrompt(draft, findings);

        assertTrue(prompt.contains("This is a research draft"));
        assertTrue(prompt.contains("Finding 1, Finding 2"));
        assertTrue(prompt.contains("SKEPTIC-LOGICAL"));
    }

    @Test
    void testPromptVariableInterpolation() throws IOException {
        String prompt = promptLoader.loadPromptWithVariables(
            AgentRole.PROSPECTOR_SOCIAL,
            Map.of(
                "query", "Climate Change",
                "previousFindings", "Global warming, CO2 emissions"
            )
        );

        assertTrue(prompt.contains("Climate Change"));
        assertTrue(prompt.contains("Global warming, CO2 emissions"));
        assertEquals(0, prompt.split("\\{").length - 1); // No uninterpolated variables
    }
}

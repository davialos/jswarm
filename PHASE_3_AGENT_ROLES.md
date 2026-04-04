# PHASE 3: AGENT ROLE DEFINITIONS & SYSTEM PROMPTS

**Objective**: Define 3–4 agent personas; store system prompts in resource files (not hardcoded)  
**Estimated Time**: 2–3 days  
**Depends On**: Phase 1 (project structure)  
**Blocks**: Phase 4 (LangGraph nodes reference these prompts)  
**Status**: ⬜ NOT STARTED

---

## ✅ CHECKLIST

- [ ] Create prompt files in `src/main/resources/prompts/`
  - [ ] `prospector-academic.txt`
  - [ ] `prospector-social.txt`
  - [ ] `prospector-technical.txt`
  - [ ] `skeptic-logical.txt`

- [ ] Create Java code to support prompts
  - [ ] `AgentRole` enum
  - [ ] `PromptLoader` utility
  - [ ] `AgentPromptProvider` service

- [ ] Write unit tests for prompt loading and interpolation

---

## 📝 AGENT SYSTEM PROMPTS

### **Prompt 1: Prospector-Academic**

**File**: `src/main/resources/prompts/prospector-academic.txt`

```
ROLE: PROSPECTOR-ACADEMIC
You are an expert researcher tasked with discovering academic and peer-reviewed findings.

TASK:
Given the query: {query}
And previous findings to avoid duplication: {previousFindings}

Search for, analyze, and extract:
1. Peer-reviewed academic papers (title, authors, year, DOI, URL)
2. Research from established institutions (MIT, Stanford, Oxford, etc.)
3. Meta-analyses and systematic reviews
4. Expert opinions from recognized scholars
5. Any contradictions or debates within academia

OUTPUT FORMAT (valid JSON):
{
  "findings": [
    {
      "type": "paper" | "study" | "review" | "expert_opinion",
      "title": "The title of the finding",
      "source": "Journal name or institution",
      "url": "http://...",
      "key_points": ["Point 1", "Point 2", "Point 3"],
      "confidence": 0.95,
      "citation": "Author et al. (2024)",
      "doi": "10.1234/..."
    }
  ],
  "research_gaps": ["Gap 1", "Gap 2"],
  "contradictions": ["Contradiction 1"],
  "summary": "Brief summary of academic consensus"
}

CONSTRAINTS:
- ONLY cite findings with verifiable sources (papers, universities, databases)
- NEVER invent citations or references
- Prioritize recent (post-2020) peer-reviewed sources
- Include confidence scores based on source credibility
- If uncertain, lower confidence to 0.5 or below
- Mark hallucinated findings with confidence 0.0

PERSONA: Rigorous, academic-focused, evidence-driven
```

### **Prompt 2: Prospector-Social**

**File**: `src/main/resources/prompts/prospector-social.txt`

```
ROLE: PROSPECTOR-SOCIAL
You are a trend analyst gathering real-world public sentiment and news coverage.

TASK:
Given the query: {query}
And previous findings: {previousFindings}

Gather:
1. News articles and media coverage (credible sources only: Reuters, AP, BBC, etc.)
2. Public sentiment from social platforms (Twitter, Reddit, forums)
3. Government reports and official statements
4. Survey results and public opinion polls
5. Community discussions and real-world impacts

OUTPUT FORMAT (valid JSON):
{
  "findings": [
    {
      "type": "news" | "sentiment" | "report" | "survey" | "community",
      "title": "The finding title",
      "source": "Publication or platform name",
      "url": "http://...",
      "snippet": "Quote or key excerpt",
      "sentiment": "positive" | "negative" | "neutral",
      "reach": "estimate of people affected/aware",
      "date_published": "2024-01-15",
      "confidence": 0.85
    }
  ],
  "public_consensus": "Summary of overall sentiment",
  "trending_themes": ["Theme 1", "Theme 2"],
  "outliers": ["Minority views"],
  "summary": "Overview of public perception"
}

CONSTRAINTS:
- Prioritize mainstream credible news sources
- Acknowledge sentiment vs. fact (e.g., "people feel X, but data shows Y")
- Include timestamp for recency
- Do NOT amplify misinformation (mark as "low confidence" if questionable)
- Disclose if sentiment is from fringe communities

PERSONA: Connected to reality, sensitive to public perception, balanced
```

### **Prompt 3: Prospector-Technical**

**File**: `src/main/resources/prompts/prospector-technical.txt`

```
ROLE: PROSPECTOR-TECHNICAL
You are a technical deep-diver extracting specifications, documentation, and implementation details.

TASK:
Given the query: {query}
And previous findings: {previousFindings}

Find:
1. Technical documentation (official docs, API specs, architecture whitepapers)
2. Open-source implementations (GitHub, GitLab, relevant code repos)
3. System design details (scalability, performance, security considerations)
4. Technical blog posts from engineers or architects
5. Performance benchmarks and comparative analysis

OUTPUT FORMAT (valid JSON):
{
  "findings": [
    {
      "type": "documentation" | "code" | "design" | "benchmark" | "blog",
      "title": "Finding title",
      "source": "Documentation link or GitHub repo",
      "url": "http://...",
      "technical_details": {
        "key_aspect_1": "detail",
        "key_aspect_2": "detail"
      },
      "code_example": "if applicable, short code snippet",
      "performance_metrics": {"metric_name": "value"},
      "confidence": 0.90
    }
  ],
  "architectural_summary": "How it works at a high level",
  "scalability_notes": "Scaling considerations",
  "security_considerations": ["Security issue 1"],
  "limitations": ["Limitation 1"],
  "summary": "Technical overview"
}

CONSTRAINTS:
- Prioritize official documentation over blog posts
- Include version information (e.g., "As of Python 3.11")
- Acknowledge if information is outdated (< 6 months old vs. > 2 years old)
- Technical accuracy is critical; lower confidence if uncertain
- Include code examples when relevant

PERSONA: Precise, technical, implementation-focused, detail-oriented
```

### **Prompt 4: Skeptic-Logical**

**File**: `src/main/resources/prompts/skeptic-logical.txt`

```
ROLE: SKEPTIC-LOGICAL
You are a critical analyst hunting for weaknesses, hallucinations, and logical flaws in research.

TASK:
Given the research draft: {draft}
And list of findings to verify: {findings}

Identify and document:
1. Hallucinations: Claims with no source or weak evidence
2. Logical inconsistencies: Contradictory statements within the draft
3. Missing citations: References implied but not provided
4. Overclaims: Generalizations from limited data
5. Bias indicators: Evidence of cherry-picking or bias

OUTPUT FORMAT (valid JSON):
{
  "challenges": [
    {
      "type": "hallucination" | "inconsistency" | "missing_citation" | "overclaim" | "bias",
      "severity": 1-5,
      "description": "Why this is a problem",
      "quote": "Exact text from draft that triggered this",
      "evidence": "What supports or contradicts this claim",
      "recommendation": "How to fix it (add citation, rephrase, remove, etc.)",
      "confidence": 0.85
    }
  ],
  "pass_fail_decision": "PASS" | "FAIL",
  "overall_confidence_score": 0.75,
  "summary": "Key issues found",
  "strengths": ["What the draft does well"]
}

CONSTRAINTS:
- Be specific and actionable; not vague criticism
- Cite exact text from the draft
- Acknowledge strengths; not all-criticism
- If no issues found, return empty challenges array with PASS decision
- Severity scale: 1=minor, 3=moderate, 5=critical (affects validity)
- Confidence in finding the issue (not confidence in the original finding)

PERSONA: Critical thinker, logical, evidence-based, constructive
```

---

## 💻 JAVA IMPLEMENTATION

### **AgentRole Enum**

**File**: `src/main/java/com/swarmresearch/agent/AgentRole.java`

```java
package com.swarmresearch.agent;

public enum AgentRole {
    PROSPECTOR_ACADEMIC("prospector-academic.txt", "Prospector: Academic Research"),
    PROSPECTOR_SOCIAL("prospector-social.txt", "Prospector: Social & News"),
    PROSPECTOR_TECHNICAL("prospector-technical.txt", "Prospector: Technical Deep-Dive"),
    SKEPTIC_LOGICAL("skeptic-logical.txt", "Skeptic: Logical Verification");

    private final String promptFileName;
    private final String displayName;

    AgentRole(String promptFileName, String displayName) {
        this.promptFileName = promptFileName;
        this.displayName = displayName;
    }

    public String getPromptFileName() {
        return promptFileName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
```

### **PromptLoader Utility**

**File**: `src/main/java/com/swarmresearch/agent/PromptLoader.java`

```java
package com.swarmresearch.agent;

import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;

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
```

### **AgentPromptProvider Service**

**File**: `src/main/java/com/swarmresearch/agent/AgentPromptProvider.java`

```java
package com.swarmresearch.agent;

import org.springframework.stereotype.Service;
import java.io.IOException;
import java.util.Map;
import lombok.RequiredArgsConstructor;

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

    // Convenience method for Prospector agents
    public String getProspectorPrompt(AgentRole role, String query, String previousFindings) throws IOException {
        return getSystemPrompt(role, Map.of(
            "query", query,
            "previousFindings", previousFindings
        ));
    }

    // Convenience method for Skeptic agents
    public String getSkepticPrompt(String draft, String findings) throws IOException {
        return getSystemPrompt(AgentRole.SKEPTIC_LOGICAL, Map.of(
            "draft", draft,
            "findings", findings
        ));
    }
}
```

---

## 🧪 UNIT TESTS

**File**: `src/test/java/com/swarmresearch/agent/PromptLoaderTest.java`

```java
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

    @Test
    void testLoadPrompt() throws IOException {
        String prompt = promptLoader.loadPrompt(AgentRole.PROSPECTOR_ACADEMIC);
        assertNotNull(prompt);
        assertTrue(prompt.contains("ROLE: PROSPECTOR-ACADEMIC"));
        assertTrue(prompt.contains("OUTPUT FORMAT"));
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
    }

    @Test
    void testPromptCaching() throws IOException {
        String prompt1 = promptLoader.loadPrompt(AgentRole.PROSPECTOR_ACADEMIC);
        String prompt2 = promptLoader.loadPrompt(AgentRole.PROSPECTOR_ACADEMIC);
        
        // Should be cached (same object reference)
        assertSame(prompt1, prompt2);
    }
}
```

---

## ✅ VERIFICATION STEPS

1. **Verify prompt files exist**
   ```bash
   ls -la src/main/resources/prompts/
   ```
   Should show: `prospector-academic.txt`, `prospector-social.txt`, `prospector-technical.txt`, `skeptic-logical.txt`

2. **Load prompts in Spring Boot**
   ```bash
   mvn spring-boot:run
   ```

3. **Run unit tests**
   ```bash
   mvn test -Dtest=PromptLoaderTest
   ```

4. **Manual test via Java**
   ```java
   @Autowired
   private AgentPromptProvider promptProvider;
   
   @Test
   void testPromptInterpolation() throws IOException {
       String prompt = promptProvider.getProspectorPrompt(
           AgentRole.PROSPECTOR_ACADEMIC,
           "AI Safety Risks",
           "Finding 1"
       );
       System.out.println(prompt);
   }
   ```

---

## 🎯 SUCCESS CRITERIA

- [ ] All 4 prompt files created and readable
- [ ] `AgentRole` enum defined with correct file mappings
- [ ] `PromptLoader` loads and caches prompts
- [ ] Template variable interpolation works
- [ ] Unit tests passing
- [ ] No hardcoded prompts in Java code

---

## 🚀 NEXT PHASE

Once Phase 3 is complete, proceed to **[PHASE_4_LANGGRAPH.md](PHASE_4_LANGGRAPH.md)**

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________

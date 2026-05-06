package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FindingContext {
    private String id;
    private String agentId;
    private String content;
    private String type;
    private String source;
    private double confidence;
    private LocalDateTime createdAt;
    private boolean timedOut;
    private boolean errored;
    private String errorMessage;

    public FindingContext(String id, String content, String type, String source, double confidence) {
        this.id = id;
        this.content = content;
        this.type = type;
        this.source = source;
        this.confidence = confidence;
        this.createdAt = LocalDateTime.now();
        this.timedOut = false;
        this.errored = false;
    }

    public static FindingContext timeout(String agentId) {
        FindingContext context = new FindingContext();
        context.setId(UUID.randomUUID().toString());
        context.setAgentId(agentId);
        context.setContent("Agent execution timed out");
        context.setType("TIMEOUT");
        context.setSource("agent");
        context.setConfidence(0.0);
        context.setCreatedAt(LocalDateTime.now());
        context.setTimedOut(true);
        context.setErrored(false);
        return context;
    }

    public static FindingContext error(String agentId, String errorMessage) {
        FindingContext context = new FindingContext();
        context.setId(UUID.randomUUID().toString());
        context.setAgentId(agentId);
        context.setContent("Agent execution error: " + errorMessage);
        context.setType("ERROR");
        context.setSource("agent");
        context.setConfidence(0.0);
        context.setCreatedAt(LocalDateTime.now());
        context.setErrored(true);
        context.setTimedOut(false);
        context.setErrorMessage(errorMessage);
        return context;
    }
}

package com.swarmresearch.streaming;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SwarmEvent {

    @JsonProperty("event_id")
    private String eventId;

    @JsonProperty("event_type")
    private String eventType;

    @JsonProperty("timestamp")
    private LocalDateTime timestamp;

    @JsonProperty("query_id")
    private String queryId;

    @JsonProperty("cycle_id")
    private String cycleId;

    @JsonProperty("message")
    private String message;

    @JsonProperty("data")
    private Map<String, Object> data;

    public static SwarmEvent agentStarted(String queryId, String agentId) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("AGENT_STARTED")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Agent started: " + agentId)
            .data(Map.of("agent_id", agentId))
            .build();
    }

    public static SwarmEvent findingDiscovered(String queryId, String findingContent) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("FINDING_DISCOVERED")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Finding: " + findingContent.substring(0, Math.min(100, findingContent.length())))
            .data(Map.of("finding_content", findingContent))
            .build();
    }

    public static SwarmEvent humanReviewNeeded(String queryId, String taskId) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("HUMAN_REVIEW_NEEDED")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Human review required")
            .data(Map.of("task_id", taskId))
            .build();
    }

    public static SwarmEvent researchComplete(String queryId) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("RESEARCH_COMPLETE")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Research completed successfully")
            .build();
    }

    public static SwarmEvent researchFailed(String queryId, String reason) {
        return SwarmEvent.builder()
            .eventId(UUID.randomUUID().toString())
            .eventType("RESEARCH_FAILED")
            .timestamp(LocalDateTime.now())
            .queryId(queryId)
            .message("Research failed: " + reason)
            .data(Map.of("reason", reason))
            .build();
    }
}

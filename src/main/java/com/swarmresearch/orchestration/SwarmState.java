package com.swarmresearch.orchestration;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SwarmState {
    @JsonProperty("queryId")
    private String queryId;

    @JsonProperty("userQuery")
    private String userQuery;

    @JsonProperty("currentCycleId")
    private String currentCycleId;

    @JsonProperty("cycleNumber")
    private Integer cycleNumber;

    @JsonProperty("agentIds")
    private List<String> agentIds;

    @JsonProperty("findingIds")
    private List<String> findingIds;

    @JsonProperty("orchestrationStatus")
    private OrchestrationStatus orchestrationStatus;

    @JsonProperty("agentStatuses")
    private Map<String, AgentStatus> agentStatuses;

    @JsonProperty("draftSummary")
    private String draftSummary;

    @JsonProperty("challengedFindingIds")
    private List<String> challengedFindingIds;

    @JsonProperty("adversarialScore")
    private Double adversarialScore;

    @JsonProperty("humanReviewTaskId")
    private String humanReviewTaskId;

    @JsonProperty("humanReviewState")
    private HumanReviewState humanReviewState;

    @JsonProperty("verifiedFactIds")
    private List<String> verifiedFactIds;

    @JsonProperty("createdAt")
    private LocalDateTime createdAt;

    @JsonProperty("lastUpdated")
    private LocalDateTime lastUpdated;

    @JsonProperty("errorMessage")
    private String errorMessage;

    @JsonProperty("retryCount")
    private Integer retryCount;

    public enum OrchestrationStatus {
        INITIALIZED,
        PROSPECTORS_ACTIVE,
        FINDINGS_CONSOLIDATED,
        SKEPTICS_ACTIVE,
        VERIFICATION_DECIDED,
        VERIFIED,
        HUMAN_REVIEW_PENDING,
        HUMAN_REVIEW_COMPLETED,
        RETRYING,
        COMPLETED,
        FAILED
    }

    public enum AgentStatus {
        PENDING,
        ACTIVE,
        GATHERING_DATA,
        ANALYZING,
        COMPLETE,
        FAILED,
        TIMEOUT
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HumanReviewState {
        @JsonProperty("status")
        private HumanReviewStatus status;

        @JsonProperty("reviewerNotes")
        private String reviewerNotes;

        @JsonProperty("approvedFindingIds")
        private List<String> approvedFindingIds;

        @JsonProperty("rejectedFindingIds")
        private List<String> rejectedFindingIds;

        @JsonProperty("reviewedAt")
        private LocalDateTime reviewedAt;

        public enum HumanReviewStatus {
            PENDING,
            APPROVED,
            REJECTED,
            REVISION_REQUESTED
        }
    }
}

package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SkepticChallengeContext {
    private String id;
    private String findingId;
    private String skepticAgentId;
    private String type;
    private String content;
    private int severity;
    private LocalDateTime createdAt;
}

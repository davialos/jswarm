package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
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
}

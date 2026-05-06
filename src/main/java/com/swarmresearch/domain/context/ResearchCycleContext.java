package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResearchCycleContext {
    private String id;
    private String queryId;
    private int cycleNumber;
    private String status;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
}

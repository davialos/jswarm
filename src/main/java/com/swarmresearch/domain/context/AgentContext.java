package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentContext {
    private String id;
    private String cycleId;
    private String name;
    private String role;
    private String status;
    private LocalDateTime createdAt;
}

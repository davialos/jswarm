package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryContext {
    private String id;
    private String text;
    private LocalDateTime createdAt;
    private String status;
}

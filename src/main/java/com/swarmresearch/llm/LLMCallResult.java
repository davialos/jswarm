package com.swarmresearch.llm;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LLMCallResult {
    private String content;
    private int tokensUsed;
    private long executionTimeMs;
    private boolean success;
    private String error;
}

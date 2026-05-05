package com.swarmresearch.llm;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LLMCall {
    private String systemPrompt;
    private String userMessage;
}

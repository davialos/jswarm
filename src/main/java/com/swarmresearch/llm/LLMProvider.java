package com.swarmresearch.llm;

import java.util.List;

public interface LLMProvider {

    LLMCallResult callLLM(String systemPrompt, String userMessage, int timeoutSeconds);

    List<LLMCallResult> callLLMBatch(List<LLMCall> calls, int timeoutSeconds);
}

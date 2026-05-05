package com.swarmresearch.llm;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class OpenAILLMProvider implements LLMProvider {

    @Value("${llm.openai.api-key:}")
    private String apiKey;

    @Value("${llm.openai.model:gpt-3.5-turbo}")
    private String model;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public LLMCallResult callLLM(String systemPrompt, String userMessage, int timeoutSeconds) {
        long startTime = System.currentTimeMillis();

        try {
            // Build request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 2000);

            List<Map<String, String>> messages = Arrays.asList(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userMessage)
            );
            requestBody.put("messages", messages);

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            // Build HTTP request
            HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI("https://api.openai.com/v1/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .build();

            // Send request
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                String error = "OpenAI API returned status " + response.statusCode();
                log.error(error);
                return new LLMCallResult(null, 0, System.currentTimeMillis() - startTime, false, error);
            }

            // Parse response
            Map<String, Object> responseMap = objectMapper.readValue(
                response.body(),
                new TypeReference<Map<String, Object>>() {}
            );

            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
            if (choices == null || choices.isEmpty()) {
                return new LLMCallResult(null, 0, System.currentTimeMillis() - startTime, false, "No choices in response");
            }

            Map<String, Object> choice = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) choice.get("message");
            String content = (String) message.get("content");

            Map<String, Object> usage = (Map<String, Object>) responseMap.get("usage");
            int tokensUsed = usage != null ? ((Number) usage.get("total_tokens")).intValue() : 0;

            long executionTime = System.currentTimeMillis() - startTime;

            log.info("LLM call succeeded in {}ms, tokens: {}", executionTime, tokensUsed);
            return new LLMCallResult(content, tokensUsed, executionTime, true, null);

        } catch (java.util.concurrent.TimeoutException e) {
            long executionTime = System.currentTimeMillis() - startTime;
            log.warn("LLM timeout after {}s", timeoutSeconds);
            return new LLMCallResult(null, 0, executionTime, false, "Timeout: " + e.getMessage());
        } catch (Exception e) {
            long executionTime = System.currentTimeMillis() - startTime;
            log.error("LLM call failed", e);
            return new LLMCallResult(null, 0, executionTime, false, e.getMessage());
        }
    }

    @Override
    public List<LLMCallResult> callLLMBatch(List<LLMCall> calls, int timeoutSeconds) {
        return calls.stream()
            .map(call -> callLLM(call.getSystemPrompt(), call.getUserMessage(), timeoutSeconds))
            .toList();
    }
}

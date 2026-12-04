package com.cachewise.provider;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.cachewise.provider.ChatProvider.ProviderResult;

@Order(2)
@Component
@ConditionalOnProperty(
        prefix = "cachewise.providers.groq",
        name = "enabled",
        havingValue = "true"
)
public class GroqProvider implements ChatProvider {

    private static final String API_URL
            = "https://api.groq.com/openai/v1/chat/completions";

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public GroqProvider(
            @Value("${cachewise.providers.groq.api-key}") String apiKey,
            @Value("${cachewise.providers.groq.model}") String model) {

        this.restClient = RestClient.builder().build();
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String getProviderName() {
        return "Groq";
    }

    @Override
    public String generateResponse(String prompt) {
        return generateResponseWithUsage(prompt).response();
    }

    @Override
    public ProviderResult generateResponseWithUsage(String prompt) {

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "Prompt cannot be empty"
            );
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Groq API key is not configured"
            );
        }

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", prompt
                        )
                ),
                "temperature", 0.2,
                "max_completion_tokens", 2048
        );

        Map<String, Object> response = restClient.post()
                .uri(API_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + apiKey)
                .body(requestBody)
                .retrieve()
                .body(new ParameterizedTypeReference<
                        Map<String, Object>>() {
                });

        if (response == null) {
            throw new IllegalStateException(
                    "Groq returned an empty response"
            );
        }

        Object choicesObject = response.get("choices");

        if (!(choicesObject instanceof List<?> choices)
                || choices.isEmpty()) {
            throw new IllegalStateException(
                    "Groq response did not contain choices"
            );
        }

        if (!(choices.get(0) instanceof Map<?, ?> firstChoice)) {
            throw new IllegalStateException(
                    "Invalid Groq response format"
            );
        }

        if (!(firstChoice.get("message") instanceof Map<?, ?> message)) {
            throw new IllegalStateException(
                    "Groq response did not contain a message"
            );
        }

        Object content = message.get("content");

        if (!(content instanceof String answer) || answer.isBlank()) {
            throw new IllegalStateException(
                    "Groq response did not contain answer content"
            );
        }

        // Extract actual token usage returned by Groq.
        Long inputTokens = null;
        Long outputTokens = null;
        Long totalTokens = null;

        Object usageObject = response.get("usage");

        if (usageObject instanceof Map<?, ?> usage) {

            inputTokens = toLong(usage.get("prompt_tokens"));
            outputTokens = toLong(usage.get("completion_tokens"));
            totalTokens = toLong(usage.get("total_tokens"));
        }

        return new ProviderResult(
                answer,
                inputTokens,
                outputTokens,
                totalTokens
        );
    }

    private Long toLong(Object value) {

        if (value instanceof Number number) {
            return number.longValue();
        }

        return null;
    }
}

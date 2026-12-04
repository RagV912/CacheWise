package com.cachewise.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class GroqModelDiscoveryService {

    private static final String MODELS_API_URL
            = "https://api.groq.com/openai/v1/models";

    private final RestClient restClient;
    private final String apiKey;

    public GroqModelDiscoveryService(
            @Value("${cachewise.providers.groq.api-key:}") String apiKey) {

        this.restClient = RestClient.builder().build();
        this.apiKey = apiKey;
    }

    public record DiscoveredModel(
            String provider,
            String modelId,
            String owner,
            Boolean active,
            Long contextWindow,
            Long maxCompletionTokens
            ) {}

    public List<DiscoveredModel> discoverModels() {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Groq API key is not configured"
            );
        }

        Map<String, Object> response = restClient.get()
                .uri(MODELS_API_URL)
                .accept(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + apiKey)
                .retrieve()
                .body(new ParameterizedTypeReference<
                        Map<String, Object>>() {
                });

        if (response == null) {
            throw new IllegalStateException(
                    "Groq returned an empty model catalogue"
            );
        }

        Object dataObject = response.get("data");

        if (!(dataObject instanceof List<?> models)) {
            throw new IllegalStateException(
                    "Groq model response has an invalid format"
            );
        }

        List<DiscoveredModel> discoveredModels = new ArrayList<>();

        for (Object item : models) {

            if (!(item instanceof Map<?, ?> model)) {
                continue;
            }

            Object idObject = model.get("id");

            if (!(idObject instanceof String modelId)
                    || modelId.isBlank()) {
                continue;
            }

            String owner = model.get("owned_by") instanceof String value
                    ? value
                    : "Unknown";

            Boolean active = model.get("active") instanceof Boolean value
                    ? value
                    : null;

            // Exclude models explicitly marked inactive.
            if (Boolean.FALSE.equals(active)) {
                continue;
            }

            Long contextWindow = toLong(
                    model.get("context_window")
            );

            Long maxCompletionTokens = toLong(
                    model.get("max_completion_tokens")
            );

            discoveredModels.add(
                    new DiscoveredModel(
                            "Groq",
                            modelId,
                            owner,
                            active,
                            contextWindow,
                            maxCompletionTokens
                    )
            );
        }

        if (discoveredModels.isEmpty()) {
            throw new IllegalStateException(
                    "Groq returned no usable models"
            );
        }

        return List.copyOf(discoveredModels);
    }

    private Long toLong(Object value) {

        if (value instanceof Number number) {
            return number.longValue();
        }

        return null;
    }
}

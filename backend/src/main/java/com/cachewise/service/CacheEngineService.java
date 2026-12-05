package com.cachewise.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.cachewise.provider.ProviderManager;

@Service
public class CacheEngineService {
    private static final Logger log = LoggerFactory.getLogger(CacheEngineService.class);
    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;
    private final AnswerStoreService answerStoreService;
    private final ProviderManager providerManager;
    private final RestClient analyticsClient;
    private final String internalServiceKey;
    private final double similarityThreshold;

    public CacheEngineService(
            EmbeddingService embeddingService,
            VectorStoreService vectorStoreService,
            AnswerStoreService answerStoreService,
            ProviderManager providerManager,
            RestClient.Builder restClientBuilder,
            @Value("${cachewise.analytics.base-url}") String analyticsUrl,
            @Value("${cachewise.analytics.internal-key}") String internalServiceKey,
            @Value("${cachewise.cache.similarity-threshold:0.90}") double similarityThreshold) {
        this.embeddingService = embeddingService;
        this.vectorStoreService = vectorStoreService;
        this.answerStoreService = answerStoreService;
        this.providerManager = providerManager;
        this.analyticsClient = restClientBuilder.baseUrl(analyticsUrl).build();
        this.internalServiceKey = internalServiceKey;
        this.similarityThreshold = similarityThreshold;
        if (similarityThreshold < 0 || similarityThreshold > 1) {
            throw new IllegalArgumentException("Similarity threshold must be between 0 and 1");
        }
        if (internalServiceKey == null || internalServiceKey.isBlank()) {
            throw new IllegalArgumentException("CACHEWISE_INTERNAL_SERVICE_KEY must be configured");
        }
    }

    public Map<String, Object> processQuery(String query) {
        return processQuery("legacy", "default", query, "default");
    }

    public Map<String, Object> processQuery(String ownerUsername, String namespace, String query) {
        return processQuery(ownerUsername, namespace, query, ownerUsername + ":" + namespace);
    }

    public Map<String, Object> processQuery(String ownerUsername, String namespace, String query, String cacheNamespace) {
        long startTime = System.nanoTime();
        if (namespace == null || namespace.isBlank() || namespace.length() > 128)
            throw new IllegalArgumentException("Namespace must contain between 1 and 128 characters");
        if (query == null || query.isBlank() || query.length() > 2000)
            throw new IllegalArgumentException("Query must contain between 1 and 2000 characters");

        float[] embedding = embeddingService.generateEmbedding(query);
        List<Map<String, Object>> matches = vectorStoreService.searchSimilar(cacheNamespace, embedding, 5);
        for (Map<String, Object> match : matches) {
            String vectorId = String.valueOf(match.get("id"));
            double similarity = ((Number) match.get("score")).doubleValue();
            if (similarity < similarityThreshold) continue;
            String cachedAnswer = answerStoreService.getAnswer(cacheNamespace, vectorId);
            if (cachedAnswer != null && !cachedAnswer.isBlank()) {
                long latency = getLatency(startTime);
                publishQueryLog(new QueryLogEvent(ownerUsername, namespace, query, cachedAnswer, "HIT",
                        similarity, latency, false, null, null, null, null));
                return Map.of("status", "HIT", "namespace", namespace, "answer", cachedAnswer,
                        "similarity", similarity, "cacheId", vectorId);
            }
        }

        ProviderManager.ProviderResponse providerResponse = providerManager.generateResponseWithProvider(query);
        String generatedAnswer = providerResponse.response();
        String providerName = providerResponse.providerName();
        Long inputTokens = providerResponse.inputTokens();
        Long outputTokens = providerResponse.outputTokens();
        Long totalTokens = providerResponse.totalTokens();
        String cacheId = UUID.randomUUID().toString();
        vectorStoreService.storeVector(cacheNamespace, cacheId, embedding);
        answerStoreService.storeAnswer(cacheNamespace, cacheId, generatedAnswer);
        long latency = getLatency(startTime);
        publishQueryLog(new QueryLogEvent(ownerUsername, namespace, query, generatedAnswer, "MISS",
                0.0, latency, true, providerName, inputTokens, outputTokens, totalTokens));
        return Map.of("status", "MISS", "namespace", namespace, "answer", generatedAnswer,
                "similarity", 0.0, "cacheId", cacheId, "provider", providerName);
    }

    private void publishQueryLog(QueryLogEvent event) {
        try {
            analyticsClient.post().uri("/internal/query-logs")
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .body(event).retrieve().toBodilessEntity();
        } catch (RestClientException exception) {
            // Analytics is non-critical: a temporary outage must not fail a successful cache response.
            log.warn("Analytics service did not accept query log; query result will still be returned: {}",
                    exception.getMessage());
        }
    }

    private long getLatency(long startTime) {
        return (System.nanoTime() - startTime) / 1_000_000;
    }

    public record QueryLogEvent(String ownerUsername, String namespace, String prompt, String answer,
            String cacheStatus, Double similarityScore, Long latencyMs, boolean modelCalled,
            String provider, Long inputTokens, Long outputTokens, Long totalTokens) { }
}

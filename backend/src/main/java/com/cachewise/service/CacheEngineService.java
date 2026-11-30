package com.cachewise.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.cachewise.entity.QueryLog;
import com.cachewise.provider.ProviderManager;
import com.cachewise.repository.QueryLogRepository;

@Service
public class CacheEngineService {

    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;
    private final AnswerStoreService answerStoreService;
    private final ProviderManager providerManager;
    private final QueryLogRepository queryLogRepository;

    private final double similarityThreshold;

    public CacheEngineService(
            EmbeddingService embeddingService,
            VectorStoreService vectorStoreService,
            AnswerStoreService answerStoreService,
            ProviderManager providerManager,
            QueryLogRepository queryLogRepository,
            @Value("${cachewise.cache.similarity-threshold:0.90}") double similarityThreshold) {

        this.embeddingService = embeddingService;
        this.vectorStoreService = vectorStoreService;
        this.answerStoreService = answerStoreService;
        this.providerManager = providerManager;
        this.queryLogRepository = queryLogRepository;
        this.similarityThreshold = similarityThreshold;

        if (similarityThreshold < 0 || similarityThreshold > 1) {
            throw new IllegalArgumentException(
                    "Similarity threshold must be between 0 and 1"
            );
        }
    }

    public Map<String, Object> processQuery(String query) {
        return processQuery("legacy", "default", query, "default");
    }

    public Map<String, Object> processQuery(String ownerUsername, String namespace, String query) {
        return processQuery(ownerUsername, namespace, query, ownerUsername + ":" + namespace);
    }

    public Map<String, Object> processQuery(
            String ownerUsername,
            String namespace,
            String query,
            String cacheNamespace) {

        long startTime = System.nanoTime();

        if (namespace == null
                || namespace.isBlank()
                || namespace.length() > 128) {
            throw new IllegalArgumentException(
                    "Namespace must contain between 1 and 128 characters"
            );
        }

        if (query == null || query.isBlank() || query.length() > 2000) {
            throw new IllegalArgumentException(
                    "Query must contain between 1 and 2000 characters"
            );
        }

        // 1. Generate embedding.
        float[] embedding = embeddingService.generateEmbedding(query);

        // 2. Search within the requested namespace.
        List<Map<String, Object>> matches
                = vectorStoreService.searchSimilar(cacheNamespace, embedding, 5);

        // 3. Check for a cache HIT.
        for (Map<String, Object> match : matches) {

            String vectorId = String.valueOf(match.get("id"));

            double similarity
                    = ((Number) match.get("score")).doubleValue();

            if (similarity < similarityThreshold) {
                continue;
            }

            String cachedAnswer
                    = answerStoreService.getAnswer(cacheNamespace, vectorId);

            if (cachedAnswer != null && !cachedAnswer.isBlank()) {

                long latency = getLatency(startTime);

                saveQueryLog(
                        ownerUsername,
                        namespace,
                        query,
                        cachedAnswer,
                        "HIT",
                        similarity,
                        latency,
                        false,
                        null,
                        null,
                        null,
                        null
                );

                return Map.of(
                        "status", "HIT",
                        "namespace", namespace,
                        "answer", cachedAnswer,
                        "similarity", similarity,
                        "cacheId", vectorId
                );
            }
        }

        // 4. Cache MISS: call an AI provider.
        ProviderManager.ProviderResponse providerResponse
                = providerManager.generateResponseWithProvider(query);

        String generatedAnswer = providerResponse.response();
        String providerName = providerResponse.providerName();

        Long inputTokens = providerResponse.inputTokens();
        Long outputTokens = providerResponse.outputTokens();
        Long totalTokens = providerResponse.totalTokens();

        // 5. Create a unique cache ID.
        String cacheId = UUID.randomUUID().toString();

        // 6. Store vector and answer.
        vectorStoreService.storeVector(
                cacheNamespace,
                cacheId,
                embedding
        );

        answerStoreService.storeAnswer(
                cacheNamespace,
                cacheId,
                generatedAnswer
        );

        long latency = getLatency(startTime);

        // 7. Record MISS and actual provider token usage.
        saveQueryLog(
                ownerUsername,
                namespace,
                query,
                generatedAnswer,
                "MISS",
                0.0,
                latency,
                true,
                providerName,
                inputTokens,
                outputTokens,
                totalTokens
        );

        // 8. Return response.
        return Map.of(
                "status", "MISS",
                "namespace", namespace,
                "answer", generatedAnswer,
                "similarity", 0.0,
                "cacheId", cacheId,
                "provider", providerName
        );
    }

    private void saveQueryLog(
            String ownerUsername,
            String namespace,
            String prompt,
            String answer,
            String status,
            double similarity,
            long latency,
            boolean modelCalled,
            String providerName,
            Long inputTokens,
            Long outputTokens,
            Long totalTokens) {

        QueryLog log = new QueryLog();

        log.setOwnerUsername(ownerUsername);
        log.setNamespace(namespace);
        log.setPrompt(prompt);
        log.setAnswer(answer);
        log.setCacheStatus(status);
        log.setSimilarityScore(similarity);
        log.setLatencyMs(latency);
        log.setModelCalled(modelCalled);
        log.setProvider(providerName);

        log.setInputTokens(inputTokens);
        log.setOutputTokens(outputTokens);
        log.setTotalTokens(totalTokens);

        queryLogRepository.save(log);
    }

    private long getLatency(long startTime) {
        return (System.nanoTime() - startTime) / 1_000_000;
    }
}

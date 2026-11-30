package com.cachewise.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cachewise.service.EmbeddingService;
import com.cachewise.service.VectorStoreService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EmbeddingTestController {

    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;

    public EmbeddingTestController(
            EmbeddingService embeddingService,
            VectorStoreService vectorStoreService) {

        this.embeddingService = embeddingService;
        this.vectorStoreService = vectorStoreService;
    }

    // Test Gemini embedding generation and Redis storage
    @GetMapping("/api/v1/embedding-test")
    public Map<String, Object> testEmbedding(
            @RequestParam String text) {

        float[] embedding
                = embeddingService.generateEmbedding(text);

        String vectorId = UUID.randomUUID().toString();

        Object redisResponse
                = vectorStoreService.storeVector(vectorId, embedding);

        return Map.of(
                "status", "SUCCESS",
                "input", text,
                "dimensions", embedding.length,
                "vectorId", vectorId,
                "redisResponse", String.valueOf(redisResponse)
        );
    }

    // Test Redis vector similarity search
    @GetMapping("/api/v1/search-test")
    public Map<String, Object> testSearch(
            @RequestParam String text) {

        float[] embedding
                = embeddingService.generateEmbedding(text);

        List<Map<String, Object>> results
                = vectorStoreService.searchSimilar(embedding, 5);

        return Map.of(
                "status", "SUCCESS",
                "query", text,
                "dimensions", embedding.length,
                "matches", results,
                "matchCount", results.size()
        );
    }
}

package com.cachewise.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class AnalyticsLogClient {
    private static final Logger log = LoggerFactory.getLogger(AnalyticsLogClient.class);
    private final RestClient client;
    private final String serviceKey;

    public AnalyticsLogClient(
            @Value("${cachewise.analytics.base-url:http://localhost:8082}") String baseUrl,
            @Value("${cachewise.analytics.internal-key}") String serviceKey) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
        this.serviceKey = serviceKey;
    }

    public void publish(QueryLogEvent event) {
        try {
            client.post()
                    .uri("/api/v1/internal/query-logs")
                    .header("X-Internal-Service-Key", serviceKey)
                    .body(event)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            log.error("Analytics service did not accept query log event: {}", ex.getMessage());
        }
    }

    public record QueryLogEvent(
            String ownerUsername, String namespace, String prompt, String answer,
            String cacheStatus, Double similarityScore, Long latencyMs, boolean modelCalled,
            String provider, Long inputTokens, Long outputTokens, Long totalTokens) {}
}

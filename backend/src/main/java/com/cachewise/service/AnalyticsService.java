package com.cachewise.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.cachewise.repository.QueryLogRepository;

@Service
public class AnalyticsService {

    private final QueryLogRepository queryLogRepository;

    public AnalyticsService(QueryLogRepository queryLogRepository) {
        this.queryLogRepository = queryLogRepository;
    }

    public Map<String, Object> getAnalytics(String ownerUsername, String namespace) {
        if (ownerUsername == null || ownerUsername.isBlank()
                || namespace == null || namespace.isBlank() || namespace.length() > 128) {
            throw new IllegalArgumentException("Invalid account or namespace");
        }

        long totalQueries = queryLogRepository.countByOwnerUsernameAndNamespace(ownerUsername, namespace);
        long cacheHits = queryLogRepository.countByOwnerUsernameAndNamespaceAndCacheStatus(
                ownerUsername, namespace, "HIT");
        long cacheMisses = queryLogRepository.countByOwnerUsernameAndNamespaceAndCacheStatus(
                ownerUsername, namespace, "MISS");
        long modelCalls = queryLogRepository.countByOwnerUsernameAndNamespaceAndModelCalled(
                ownerUsername, namespace, true);

        double hitRate = totalQueries == 0 ? 0.0 : (cacheHits * 100.0) / totalQueries;
        Double averageHitLatency = queryLogRepository.findAverageLatency(ownerUsername, namespace, "HIT");
        Double averageMissLatency = queryLogRepository.findAverageLatency(ownerUsername, namespace, "MISS");
        Double overallAverageLatency = queryLogRepository.findOverallAverageLatency(ownerUsername, namespace);

        Map<String, Object> analytics = new LinkedHashMap<>();
        analytics.put("namespace", namespace);
        analytics.put("totalQueries", totalQueries);
        analytics.put("cacheHits", cacheHits);
        analytics.put("cacheMisses", cacheMisses);
        analytics.put("modelCalls", modelCalls);
        analytics.put("hitRatePercentage", round(hitRate));
        analytics.put("averageHitLatencyMs", round(averageHitLatency));
        analytics.put("averageMissLatencyMs", round(averageMissLatency));
        analytics.put("overallAverageLatencyMs", round(overallAverageLatency));
        return analytics;
    }

    private double round(Double value) {
        return value == null ? 0.0 : Math.round(value * 100.0) / 100.0;
    }
}

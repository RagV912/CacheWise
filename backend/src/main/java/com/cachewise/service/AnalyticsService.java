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

    public Map<String, Object> getAnalytics(String namespace) {

        if (namespace == null
                || namespace.isBlank()
                || namespace.length() > 128) {
            throw new IllegalArgumentException(
                    "Namespace must contain between 1 and 128 characters"
            );
        }

        long totalQueries
                = queryLogRepository.countByNamespace(namespace);

        long cacheHits
                = queryLogRepository.countByNamespaceAndCacheStatus(
                        namespace, "HIT"
                );

        long cacheMisses
                = queryLogRepository.countByNamespaceAndCacheStatus(
                        namespace, "MISS"
                );

        long modelCalls
                = queryLogRepository.countByNamespaceAndModelCalled(
                        namespace, true
                );

        double hitRate = totalQueries == 0
                ? 0.0
                : (cacheHits * 100.0) / totalQueries;

        Double averageHitLatency
                = queryLogRepository.findAverageLatency(namespace, "HIT");

        Double averageMissLatency
                = queryLogRepository.findAverageLatency(namespace, "MISS");

        Double overallAverageLatency
                = queryLogRepository.findOverallAverageLatency(namespace);

        Map<String, Object> analytics = new LinkedHashMap<>();

        analytics.put("namespace", namespace);
        analytics.put("totalQueries", totalQueries);
        analytics.put("cacheHits", cacheHits);
        analytics.put("cacheMisses", cacheMisses);
        analytics.put("modelCalls", modelCalls);

        analytics.put(
                "hitRatePercentage",
                round(hitRate)
        );

        analytics.put(
                "averageHitLatencyMs",
                round(averageHitLatency)
        );

        analytics.put(
                "averageMissLatencyMs",
                round(averageMissLatency)
        );

        analytics.put(
                "overallAverageLatencyMs",
                round(overallAverageLatency)
        );

        return analytics;
    }

    private double round(Double value) {
        if (value == null) {
            return 0.0;
        }

        return Math.round(value * 100.0) / 100.0;
    }
}

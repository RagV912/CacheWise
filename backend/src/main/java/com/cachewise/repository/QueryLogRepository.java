package com.cachewise.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cachewise.entity.QueryLog;

public interface QueryLogRepository extends JpaRepository<QueryLog, Long> {

    long countByNamespace(String namespace);

    long countByNamespaceAndCacheStatus(
            String namespace,
            String cacheStatus
    );

    long countByNamespaceAndModelCalled(
            String namespace,
            boolean modelCalled
    );

    List<QueryLog> findTop50ByNamespaceOrderByCreatedAtDesc(
            String namespace
    );

    @Query("""
            SELECT AVG(q.latencyMs)
            FROM QueryLog q
            WHERE q.namespace = :namespace
            AND q.cacheStatus = :status
            """)
    Double findAverageLatency(
            @Param("namespace") String namespace,
            @Param("status") String status
    );

    @Query("""
            SELECT AVG(q.latencyMs)
            FROM QueryLog q
            WHERE q.namespace = :namespace
            """)
    Double findOverallAverageLatency(
            @Param("namespace") String namespace
    );
}

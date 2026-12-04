package com.cachewise.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cachewise.entity.QueryLog;

public interface QueryLogRepository extends JpaRepository<QueryLog, Long> {

    long countByOwnerUsernameAndNamespace(String ownerUsername, String namespace);

    long countByOwnerUsernameAndNamespaceAndCacheStatus(
            String ownerUsername, String namespace, String cacheStatus);

    long countByOwnerUsernameAndNamespaceAndModelCalled(
            String ownerUsername, String namespace, boolean modelCalled);

    List<QueryLog> findTop50ByOwnerUsernameAndNamespaceOrderByCreatedAtDesc(
            String ownerUsername, String namespace);

    @Query("""
            SELECT AVG(q.latencyMs)
            FROM QueryLog q
            WHERE q.ownerUsername = :owner
              AND q.namespace = :namespace
              AND q.cacheStatus = :status
            """)
    Double findAverageLatency(
            @Param("owner") String owner,
            @Param("namespace") String namespace,
            @Param("status") String status);

    @Query("""
            SELECT AVG(q.latencyMs)
            FROM QueryLog q
            WHERE q.ownerUsername = :owner
              AND q.namespace = :namespace
            """)
    Double findOverallAverageLatency(
            @Param("owner") String owner,
            @Param("namespace") String namespace);

    @Modifying
    @Query("UPDATE QueryLog q SET q.ownerUsername = :owner WHERE q.ownerUsername IS NULL")
    int attributeLegacyRowsTo(@Param("owner") String owner);
}

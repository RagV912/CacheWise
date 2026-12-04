package com.cachewise.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cachewise.entity.UpdateHistory;

public interface UpdateHistoryRepository
        extends JpaRepository<UpdateHistory, Long> {

    Optional<UpdateHistory> findByBatchId(String batchId);

    List<UpdateHistory>
            findTop50ByOrderByStartedAtDesc();

    List<UpdateHistory>
            findByStatusOrderByStartedAtDesc(String status);

    long countByStatus(String status);

    long countByUpdateType(String updateType);
}

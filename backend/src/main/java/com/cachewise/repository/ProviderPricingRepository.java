package com.cachewise.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cachewise.entity.ProviderPricing;

public interface ProviderPricingRepository
        extends JpaRepository<ProviderPricing, Long> {

    // Find the currently active pricing for a provider and model.
    Optional<ProviderPricing>
            findFirstByProviderAndModelAndActiveTrueOrderByVersionDesc(
                    String provider,
                    String model
            );

    // Retrieve all active pricing records.
    List<ProviderPricing> findByActiveTrue();

    // Retrieve all pricing versions for a provider and model.
    List<ProviderPricing>
            findByProviderAndModelOrderByVersionDesc(
                    String provider,
                    String model
            );

    // Find the latest version number.
    @Query("""
            SELECT COALESCE(MAX(p.version), 0)
            FROM ProviderPricing p
            WHERE p.provider = :provider
            AND p.model = :model
            """)
    Integer findLatestVersion(
            @Param("provider") String provider,
            @Param("model") String model
    );

    // Check whether active pricing already exists.
    boolean existsByProviderAndModelAndActiveTrue(
            String provider,
            String model
    );

    // Deactivate previous versions when a new version is activated.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ProviderPricing p
            SET p.active = false,
                p.effectiveUntil = :effectiveUntil
            WHERE p.provider = :provider
            AND p.model = :model
            AND p.active = true
            """)
    int deactivatePreviousVersions(
            @Param("provider") String provider,
            @Param("model") String model,
            @Param("effectiveUntil") LocalDateTime effectiveUntil
    );

    // Find the latest pricing update across the database.
    @Query("""
            SELECT MAX(p.updatedAt)
            FROM ProviderPricing p
            """)
    LocalDateTime findLastPricingUpdate();
}

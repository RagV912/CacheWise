package com.cachewise.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cachewise.entity.ProviderModel;

public interface ProviderModelRepository
        extends JpaRepository<ProviderModel, Long> {

    Optional<ProviderModel> findByProviderAndModelId(
            String provider,
            String modelId
    );

    List<ProviderModel> findByProvider(String provider);

    List<ProviderModel> findByAvailableTrue();

    List<ProviderModel> findByProviderAndAvailableTrue(
            String provider
    );

    boolean existsByProviderAndModelId(
            String provider,
            String modelId
    );
}

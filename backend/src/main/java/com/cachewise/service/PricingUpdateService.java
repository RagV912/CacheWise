package com.cachewise.service;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cachewise.entity.ProviderPricing;
import com.cachewise.repository.ProviderPricingRepository;

@Service
public class PricingUpdateService {

    private final ProviderPricingRepository pricingRepository;

    public PricingUpdateService(
            ProviderPricingRepository pricingRepository) {
        this.pricingRepository = pricingRepository;
    }

    public record PricingUpdateRequest(
            String provider,
            String model,
            Double inputPricePerMillion,
            Double outputPricePerMillion,
            String currency,
            String source
            ) {}

    public record PricingUpdateResult(
            String provider,
            String model,
            Integer version,
            boolean updated,
            String message
            ) {}

    @Transactional
    public PricingUpdateResult updatePricing(
            PricingUpdateRequest request) {

        validateRequest(request);

        String provider = request.provider().trim();
        String model = request.model().trim();
        String currency = request.currency().trim().toUpperCase();

        var currentPricing
                = pricingRepository
                        .findFirstByProviderAndModelAndActiveTrueOrderByVersionDesc(
                                provider,
                                model
                        );

        // Avoid creating duplicate versions when prices have not changed.
        if (currentPricing.isPresent()) {

            ProviderPricing existing = currentPricing.get();

            boolean unchanged
                    = existing.getInputPricePerMillion()
                            .compareTo(request.inputPricePerMillion()) == 0
                    && existing.getOutputPricePerMillion()
                            .compareTo(request.outputPricePerMillion()) == 0
                    && existing.getCurrency().equalsIgnoreCase(currency);

            if (unchanged) {
                return new PricingUpdateResult(
                        provider,
                        model,
                        existing.getVersion(),
                        false,
                        "Pricing is already up to date"
                );
            }
        }

        LocalDateTime now = LocalDateTime.now();

        Integer latestVersion
                = pricingRepository.findLatestVersion(provider, model);

        int nextVersion = latestVersion + 1;

        // Preserve the previous version.
        pricingRepository.deactivatePreviousVersions(
                provider,
                model,
                now
        );

        // Create a new pricing version.
        ProviderPricing newPricing = new ProviderPricing();

        newPricing.setProvider(provider);
        newPricing.setModel(model);

        newPricing.setInputPricePerMillion(
                request.inputPricePerMillion()
        );

        newPricing.setOutputPricePerMillion(
                request.outputPricePerMillion()
        );

        newPricing.setCurrency(currency);
        newPricing.setSource(request.source().trim());

        newPricing.setEffectiveFrom(now);
        newPricing.setVersion(nextVersion);
        newPricing.setActive(true);

        newPricing.setUpdatedBy("AUTOMATIC_UPDATE");
        newPricing.setUpdateBatchId(UUID.randomUUID().toString());

        pricingRepository.save(newPricing);

        return new PricingUpdateResult(
                provider,
                model,
                nextVersion,
                true,
                "New pricing version created successfully"
        );
    }

    private void validateRequest(PricingUpdateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Pricing update request cannot be null"
            );
        }

        if (request.provider() == null
                || request.provider().isBlank()
                || request.provider().length() > 50) {
            throw new IllegalArgumentException(
                    "Invalid provider name"
            );
        }

        if (request.model() == null
                || request.model().isBlank()
                || request.model().length() > 100) {
            throw new IllegalArgumentException(
                    "Invalid model name"
            );
        }

        if (request.inputPricePerMillion() == null
                || request.outputPricePerMillion() == null
                || !Double.isFinite(request.inputPricePerMillion())
                || !Double.isFinite(request.outputPricePerMillion())
                || request.inputPricePerMillion() < 0
                || request.outputPricePerMillion() < 0) {
            throw new IllegalArgumentException(
                    "Pricing must be finite and cannot be negative"
            );
        }

        if (request.currency() == null
                || !request.currency().trim().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException(
                    "Currency must be a three-letter currency code"
            );
        }

        if (request.source() == null
                || request.source().isBlank()
                || request.source().length() > 500) {
            throw new IllegalArgumentException(
                    "A valid pricing source is required"
            );
        }
    }
}

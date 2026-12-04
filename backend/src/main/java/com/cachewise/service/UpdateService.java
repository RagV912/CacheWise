package com.cachewise.service;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.cachewise.entity.UpdateHistory;
import com.cachewise.repository.UpdateHistoryRepository;

@Service
public class UpdateService {

    private final PricingUpdateService pricingUpdateService;
    private final UpdateHistoryRepository historyRepository;

    public UpdateService(
            PricingUpdateService pricingUpdateService,
            UpdateHistoryRepository historyRepository) {

        this.pricingUpdateService = pricingUpdateService;
        this.historyRepository = historyRepository;
    }

    public record UpdateResult(
            String batchId,
            String updateType,
            String status,
            int recordsUpdated,
            String message
            ) {}

    public UpdateResult updatePricing(
            PricingUpdateService.PricingUpdateRequest request,
            String triggerType) {

        validateTrigger(triggerType);

        String batchId = UUID.randomUUID().toString();

        // 1. Create an audit record.
        UpdateHistory history = new UpdateHistory();

        history.setBatchId(batchId);
        history.setUpdateType("PRICING");
        history.setTriggerType(triggerType);
        history.setStatus("RUNNING");
        history.setRecordsUpdated(0);
        history.setMessage("Pricing update started");

        historyRepository.save(history);

        try {

            // 2. Execute the pricing update.
            PricingUpdateService.PricingUpdateResult result
                    = pricingUpdateService.updatePricing(request);

            int recordsUpdated = result.updated() ? 1 : 0;

            // 3. Record successful completion.
            history.setStatus("SUCCESS");
            history.setRecordsUpdated(recordsUpdated);
            history.setMessage(result.message());
            history.setCompletedAt(LocalDateTime.now());

            historyRepository.save(history);

            return new UpdateResult(
                    batchId,
                    "PRICING",
                    "SUCCESS",
                    recordsUpdated,
                    result.message()
            );

        } catch (RuntimeException exception) {

            // 4. Record failure without deleting the previous pricing.
            history.setStatus("FAILED");
            history.setRecordsUpdated(0);
            history.setMessage("Pricing update failed");
            history.setErrorDetails(exception.getMessage());
            history.setCompletedAt(LocalDateTime.now());

            historyRepository.save(history);

            throw exception;
        }
    }

    private void validateTrigger(String triggerType) {

        if (triggerType == null
                || !triggerType.matches("MANUAL|SCHEDULED|COMMAND")) {

            throw new IllegalArgumentException(
                    "Trigger must be MANUAL, SCHEDULED or COMMAND"
            );
        }
    }
}

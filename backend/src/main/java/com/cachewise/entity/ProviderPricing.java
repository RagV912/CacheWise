package com.cachewise.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "provider_pricing")
public class ProviderPricing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String provider;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(nullable = false)
    private Double inputPricePerMillion;

    @Column(nullable = false)
    private Double outputPricePerMillion;

    @Column(nullable = false, length = 10)
    private String currency;

    @Column(length = 500)
    private String source;

    // Pricing validity period.
    @Column(nullable = false)
    private LocalDateTime effectiveFrom;

    private LocalDateTime effectiveUntil;

    // Version management.
    @Column(nullable = false)
    private Integer version = 1;

    @Column(nullable = false)
    private boolean active = true;

    // Update tracking.
    private LocalDateTime updatedAt;

    @Column(length = 100)
    private String updatedBy;

    @Column(length = 100)
    private String updateBatchId;

    public ProviderPricing() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();

        if (effectiveFrom == null) {
            effectiveFrom = now;
        }

        if (version == null) {
            version = 1;
        }

        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Double getInputPricePerMillion() {
        return inputPricePerMillion;
    }

    public void setInputPricePerMillion(Double price) {
        this.inputPricePerMillion = price;
    }

    public Double getOutputPricePerMillion() {
        return outputPricePerMillion;
    }

    public void setOutputPricePerMillion(Double price) {
        this.outputPricePerMillion = price;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDateTime effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public LocalDateTime getEffectiveUntil() {
        return effectiveUntil;
    }

    public void setEffectiveUntil(LocalDateTime effectiveUntil) {
        this.effectiveUntil = effectiveUntil;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public String getUpdateBatchId() {
        return updateBatchId;
    }

    public void setUpdateBatchId(String updateBatchId) {
        this.updateBatchId = updateBatchId;
    }
}

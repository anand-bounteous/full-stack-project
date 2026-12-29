package com.insurance.claims.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_number", nullable = false, unique = true, length = 32)
    private String claimNumber;

    @Column(name = "policy_number", nullable = false, length = 32)
    private String policyNumber;

    @Column(nullable = false, length = 64)
    private String claimant;

    @Column(name = "claim_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal claimAmount;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ClaimStatus status;

    @Column(name = "process_instance_id", length = 64)
    private String processInstanceId;

    @Column(name = "coverage_reason", length = 255)
    private String coverageReason;

    @Column(name = "payment_reference", length = 64)
    private String paymentReference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Claim() {
    }

    public Claim(String claimNumber, String policyNumber, String claimant, BigDecimal claimAmount, String description) {
        this.claimNumber = claimNumber;
        this.policyNumber = policyNumber;
        this.claimant = claimant;
        this.claimAmount = claimAmount;
        this.description = description;
        this.status = ClaimStatus.SUBMITTED;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getClaimNumber() { return claimNumber; }
    public String getPolicyNumber() { return policyNumber; }
    public String getClaimant() { return claimant; }
    public BigDecimal getClaimAmount() { return claimAmount; }
    public String getDescription() { return description; }
    public ClaimStatus getStatus() { return status; }
    public String getProcessInstanceId() { return processInstanceId; }
    public String getCoverageReason() { return coverageReason; }
    public String getPaymentReference() { return paymentReference; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setStatus(ClaimStatus status) { this.status = status; }
    public void setProcessInstanceId(String processInstanceId) { this.processInstanceId = processInstanceId; }
    public void setCoverageReason(String coverageReason) { this.coverageReason = coverageReason; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
}

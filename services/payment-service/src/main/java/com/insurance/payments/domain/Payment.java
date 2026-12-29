package com.insurance.payments.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_reference", nullable = false, unique = true, length = 40)
    private String paymentReference;

    /** Unique so that retries from the workflow are idempotent. */
    @Column(name = "claim_number", nullable = false, unique = true, length = 32)
    private String claimNumber;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "payee_name", length = 120)
    private String payeeName;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Payment() {
    }

    public Payment(String paymentReference, String claimNumber, BigDecimal amount, String payeeName, String status) {
        this.paymentReference = paymentReference;
        this.claimNumber = claimNumber;
        this.amount = amount;
        this.payeeName = payeeName;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public String getPaymentReference() { return paymentReference; }
    public String getClaimNumber() { return claimNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
}

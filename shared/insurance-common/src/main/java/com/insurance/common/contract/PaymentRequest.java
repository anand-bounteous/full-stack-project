package com.insurance.common.contract;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Request sent by claim-service to payment-service when a claim is approved. */
public record PaymentRequest(
        @NotBlank String claimNumber,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        String payeeName) {
}

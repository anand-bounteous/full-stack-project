package com.insurance.common.contract;

import java.math.BigDecimal;

public record PaymentResponse(
        String paymentReference,
        String claimNumber,
        BigDecimal amount,
        String status) {
}

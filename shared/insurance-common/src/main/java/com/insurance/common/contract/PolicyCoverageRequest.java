package com.insurance.common.contract;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Request sent by claim-service to policy-service to check whether a claim is covered. */
public record PolicyCoverageRequest(
        @NotBlank String policyNumber,
        @NotNull @DecimalMin("0.01") BigDecimal claimAmount) {
}

package com.insurance.claims.api.dto;

import com.insurance.claims.domain.Claim;
import com.insurance.claims.domain.ClaimStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;

public final class ClaimDtos {

    private ClaimDtos() {
    }

    public record SubmitClaimRequest(
            @NotBlank String policyNumber,
            @NotNull @DecimalMin("0.01") BigDecimal claimAmount,
            @Size(max = 1000) String description) {
    }

    public record ClaimResponse(
            String claimNumber,
            String policyNumber,
            String claimant,
            BigDecimal claimAmount,
            String description,
            ClaimStatus status,
            String coverageReason,
            String paymentReference,
            String processInstanceId,
            Instant createdAt) {

        public static ClaimResponse from(Claim claim) {
            return new ClaimResponse(
                    claim.getClaimNumber(),
                    claim.getPolicyNumber(),
                    claim.getClaimant(),
                    claim.getClaimAmount(),
                    claim.getDescription(),
                    claim.getStatus(),
                    claim.getCoverageReason(),
                    claim.getPaymentReference(),
                    claim.getProcessInstanceId(),
                    claim.getCreatedAt());
        }
    }

    public record TaskResponse(
            String taskId,
            String name,
            String claimNumber,
            long claimId,
            BigDecimal claimAmount,
            Date createdAt) {
    }

    public record DecisionRequest(
            @NotNull Boolean approved,
            @Size(max = 500) String comment) {
    }
}

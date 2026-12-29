package com.insurance.common.contract;

import java.math.BigDecimal;

/** decision is COVERED or NOT_COVERED; reason explains the outcome (e.g. POLICY_INACTIVE). */
public record PolicyCoverageResponse(
        String policyNumber,
        String decision,
        String reason,
        BigDecimal coverageLimit) {
}

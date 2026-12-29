package com.insurance.common.process;

/** Process variable names shared by the Camunda 7 workflows across services. */
public final class CamundaVariables {

    public static final String CLAIM_ID = "claimId";
    public static final String CLAIM_NUMBER = "claimNumber";
    public static final String CLAIMANT = "claimant";
    public static final String POLICY_NUMBER = "policyNumber";
    public static final String CLAIM_AMOUNT = "claimAmount";
    public static final String COVERAGE_DECISION = "coverageDecision";
    public static final String COVERAGE_REASON = "coverageReason";
    public static final String COVERAGE_LIMIT = "coverageLimit";
    public static final String POLICY_FOUND = "policyFound";
    public static final String POLICY_ACTIVE = "policyActive";
    public static final String APPROVED = "approved";
    public static final String DECISION_COMMENT = "decisionComment";
    public static final String TARGET_STATUS = "targetStatus";
    public static final String PAYMENT_REFERENCE = "paymentReference";

    private CamundaVariables() {
    }
}

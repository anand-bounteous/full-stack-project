package com.insurance.claims.workflow.delegates;

import static com.insurance.common.process.CamundaVariables.CLAIM_AMOUNT;
import static com.insurance.common.process.CamundaVariables.COVERAGE_DECISION;
import static com.insurance.common.process.CamundaVariables.COVERAGE_REASON;
import static com.insurance.common.process.CamundaVariables.POLICY_NUMBER;

import com.insurance.claims.client.PolicyServiceClient;
import com.insurance.common.contract.PolicyCoverageRequest;
import com.insurance.common.contract.PolicyCoverageResponse;
import java.math.BigDecimal;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/** Calls policy-service over REST and publishes the coverage decision into the process. */
@Component("verifyPolicyDelegate")
public class VerifyPolicyDelegate implements JavaDelegate {

    private final PolicyServiceClient policyService;

    public VerifyPolicyDelegate(PolicyServiceClient policyService) {
        this.policyService = policyService;
    }

    @Override
    public void execute(DelegateExecution execution) {
        String policyNumber = (String) execution.getVariable(POLICY_NUMBER);
        BigDecimal amount = BigDecimal.valueOf(((Number) execution.getVariable(CLAIM_AMOUNT)).doubleValue());

        PolicyCoverageResponse response = policyService.evaluateCoverage(new PolicyCoverageRequest(policyNumber, amount));

        execution.setVariable(COVERAGE_DECISION, response.decision());
        execution.setVariable(COVERAGE_REASON, response.reason());
    }
}

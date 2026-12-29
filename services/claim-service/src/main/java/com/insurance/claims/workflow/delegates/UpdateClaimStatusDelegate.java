package com.insurance.claims.workflow.delegates;

import static com.insurance.common.process.CamundaVariables.CLAIM_ID;
import static com.insurance.common.process.CamundaVariables.COVERAGE_REASON;
import static com.insurance.common.process.CamundaVariables.PAYMENT_REFERENCE;
import static com.insurance.common.process.CamundaVariables.TARGET_STATUS;

import com.insurance.claims.domain.Claim;
import com.insurance.claims.domain.ClaimRepository;
import com.insurance.claims.domain.ClaimStatus;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * Writes workflow progress back to the claims table. The target status comes from the
 * BPMN input parameter "targetStatus", so one delegate serves several process steps.
 * Runs in the same transaction as the process engine.
 */
@Component("updateClaimStatusDelegate")
public class UpdateClaimStatusDelegate implements JavaDelegate {

    private final ClaimRepository claims;

    public UpdateClaimStatusDelegate(ClaimRepository claims) {
        this.claims = claims;
    }

    @Override
    public void execute(DelegateExecution execution) {
        long claimId = ((Number) execution.getVariable(CLAIM_ID)).longValue();
        ClaimStatus target = ClaimStatus.valueOf((String) execution.getVariable(TARGET_STATUS));

        Claim claim = claims.findById(claimId)
                .orElseThrow(() -> new IllegalStateException("Claim not found for workflow: " + claimId));
        claim.setStatus(target);

        Object reason = execution.getVariable(COVERAGE_REASON);
        if (reason != null) {
            claim.setCoverageReason(reason.toString());
        }
        Object paymentReference = execution.getVariable(PAYMENT_REFERENCE);
        if (paymentReference != null) {
            claim.setPaymentReference(paymentReference.toString());
        }
    }
}

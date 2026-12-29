package com.insurance.policy.workflow;

import static com.insurance.common.process.CamundaVariables.COVERAGE_LIMIT;
import static com.insurance.common.process.CamundaVariables.POLICY_ACTIVE;
import static com.insurance.common.process.CamundaVariables.POLICY_FOUND;
import static com.insurance.common.process.CamundaVariables.POLICY_NUMBER;

import com.insurance.policy.domain.Policy;
import com.insurance.policy.domain.PolicyRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/** Loads the policy and publishes found / active / limit flags for the gateways. */
@Component("policyLookupDelegate")
public class PolicyLookupDelegate implements JavaDelegate {

    private final PolicyRepository policies;

    public PolicyLookupDelegate(PolicyRepository policies) {
        this.policies = policies;
    }

    @Override
    public void execute(DelegateExecution execution) {
        String policyNumber = (String) execution.getVariable(POLICY_NUMBER);
        Optional<Policy> found = policies.findByPolicyNumber(policyNumber);

        execution.setVariable(POLICY_FOUND, found.isPresent());
        execution.setVariable(POLICY_ACTIVE, found
                .map(p -> p.getStatus() == Policy.Status.ACTIVE && !p.getExpiryDate().isBefore(LocalDate.now()))
                .orElse(false));
        found.ifPresent(p -> execution.setVariable(COVERAGE_LIMIT, p.getCoverageLimit().doubleValue()));
    }
}

package com.insurance.policy.workflow;

import static com.insurance.common.process.CamundaVariables.COVERAGE_DECISION;
import static com.insurance.common.process.CamundaVariables.COVERAGE_REASON;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * Terminal decision step. The BPMN passes "decision" and "reason" as input parameters
 * (camunda:inputOutput) so one delegate serves every outcome branch.
 */
@Component("setCoverageDecisionDelegate")
public class SetCoverageDecisionDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        execution.setVariable(COVERAGE_DECISION, execution.getVariable("decision"));
        execution.setVariable(COVERAGE_REASON, execution.getVariable("reason"));
    }
}

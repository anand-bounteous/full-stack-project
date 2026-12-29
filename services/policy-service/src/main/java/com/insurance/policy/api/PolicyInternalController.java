package com.insurance.policy.api;

import static com.insurance.common.process.CamundaVariables.CLAIM_AMOUNT;
import static com.insurance.common.process.CamundaVariables.COVERAGE_DECISION;
import static com.insurance.common.process.CamundaVariables.COVERAGE_LIMIT;
import static com.insurance.common.process.CamundaVariables.COVERAGE_REASON;
import static com.insurance.common.process.CamundaVariables.POLICY_NUMBER;

import com.insurance.common.contract.PolicyCoverageRequest;
import com.insurance.common.contract.PolicyCoverageResponse;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.runtime.ProcessInstanceWithVariables;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Synchronous service-to-service endpoint. Each evaluation runs the Camunda
 * "coverage-evaluation" process to completion and returns its decision variables.
 */
@RestController
@RequestMapping("/internal/policies")
public class PolicyInternalController {

    private final RuntimeService runtimeService;

    public PolicyInternalController(RuntimeService runtimeService) {
        this.runtimeService = runtimeService;
    }

    @PostMapping("/coverage-evaluations")
    public PolicyCoverageResponse evaluate(@Valid @RequestBody PolicyCoverageRequest request) {
        Map<String, Object> variables = new HashMap<>();
        variables.put(POLICY_NUMBER, request.policyNumber());
        variables.put(CLAIM_AMOUNT, request.claimAmount().doubleValue());

        ProcessInstanceWithVariables result = runtimeService
                .createProcessInstanceByKey("coverage-evaluation")
                .setVariables(variables)
                .executeWithVariablesInReturn();

        Map<String, Object> out = result.getVariables();
        Object limit = out.get(COVERAGE_LIMIT);
        return new PolicyCoverageResponse(
                request.policyNumber(),
                (String) out.get(COVERAGE_DECISION),
                (String) out.get(COVERAGE_REASON),
                limit == null ? null : BigDecimal.valueOf(((Number) limit).doubleValue()));
    }
}

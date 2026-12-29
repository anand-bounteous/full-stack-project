package com.insurance.claims.service;

import static com.insurance.common.process.CamundaVariables.APPROVED;
import static com.insurance.common.process.CamundaVariables.CLAIMANT;
import static com.insurance.common.process.CamundaVariables.CLAIM_AMOUNT;
import static com.insurance.common.process.CamundaVariables.CLAIM_ID;
import static com.insurance.common.process.CamundaVariables.CLAIM_NUMBER;
import static com.insurance.common.process.CamundaVariables.DECISION_COMMENT;
import static com.insurance.common.process.CamundaVariables.POLICY_NUMBER;

import com.insurance.claims.api.dto.ClaimDtos.ClaimResponse;
import com.insurance.claims.api.dto.ClaimDtos.SubmitClaimRequest;
import com.insurance.claims.api.dto.ClaimDtos.TaskResponse;
import com.insurance.claims.domain.Claim;
import com.insurance.claims.domain.ClaimRepository;
import com.insurance.common.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.runtime.ProcessInstance;
import org.camunda.bpm.engine.task.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {

    public static final String PROCESS_KEY = "claim-review";

    private final ClaimRepository claims;
    private final RuntimeService runtimeService;
    private final TaskService taskService;

    public ClaimService(ClaimRepository claims, RuntimeService runtimeService, TaskService taskService) {
        this.claims = claims;
        this.runtimeService = runtimeService;
        this.taskService = taskService;
    }

    /** Persists the claim, then starts the Camunda claim-review process with it as business key. */
    @Transactional
    public ClaimResponse submit(String username, SubmitClaimRequest request) {
        Claim claim = new Claim(
                newClaimNumber(),
                request.policyNumber(),
                username,
                request.claimAmount(),
                request.description());
        claims.save(claim);

        Map<String, Object> variables = new HashMap<>();
        variables.put(CLAIM_ID, claim.getId());
        variables.put(CLAIM_NUMBER, claim.getClaimNumber());
        variables.put(POLICY_NUMBER, request.policyNumber());
        variables.put(CLAIM_AMOUNT, request.claimAmount().doubleValue());
        variables.put(CLAIMANT, username);

        ProcessInstance instance = runtimeService.startProcessInstanceByKey(
                PROCESS_KEY, claim.getClaimNumber(), variables);
        claim.setProcessInstanceId(instance.getId());
        return ClaimResponse.from(claim);
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> list(String username, boolean adjuster) {
        List<Claim> found = adjuster
                ? claims.findAllByOrderByCreatedAtDesc()
                : claims.findByClaimantOrderByCreatedAtDesc(username);
        return found.stream().map(ClaimResponse::from).toList();
    }

    /** Claimants can only read their own claims; adjusters can read any claim. */
    @Transactional(readOnly = true)
    public ClaimResponse get(String username, boolean adjuster, String claimNumber) {
        Claim claim = claims.findByClaimNumber(claimNumber)
                .filter(c -> adjuster || c.getClaimant().equals(username))
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found: " + claimNumber));
        return ClaimResponse.from(claim);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> openTasks() {
        return taskService.createTaskQuery()
                .processDefinitionKey(PROCESS_KEY)
                .active()
                .orderByTaskCreateTime().desc()
                .list()
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    @Transactional
    public void completeTask(String taskId, boolean approved, String comment) {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null) {
            throw new ResourceNotFoundException("Task not found: " + taskId);
        }
        Map<String, Object> variables = new HashMap<>();
        variables.put(APPROVED, approved);
        variables.put(DECISION_COMMENT, comment == null ? "" : comment);
        taskService.complete(taskId, variables);
    }

    private TaskResponse toTaskResponse(Task task) {
        Map<String, Object> vars = taskService.getVariables(task.getId(),
                List.of(CLAIM_ID, CLAIM_NUMBER, CLAIM_AMOUNT));
        return new TaskResponse(
                task.getId(),
                task.getName(),
                (String) vars.get(CLAIM_NUMBER),
                ((Number) vars.get(CLAIM_ID)).longValue(),
                BigDecimal.valueOf(((Number) vars.get(CLAIM_AMOUNT)).doubleValue()),
                task.getCreateTime());
    }

    private static String newClaimNumber() {
        return "CLM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }
}

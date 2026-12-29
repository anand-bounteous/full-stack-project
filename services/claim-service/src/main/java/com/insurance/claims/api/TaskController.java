package com.insurance.claims.api;

import com.insurance.claims.api.dto.ClaimDtos.DecisionRequest;
import com.insurance.claims.api.dto.ClaimDtos.TaskResponse;
import com.insurance.claims.service.ClaimService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Camunda user tasks for adjusters. Access requires ROLE_ADJUSTER (see SecurityConfig). */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final ClaimService claims;

    public TaskController(ClaimService claims) {
        this.claims = claims;
    }

    @GetMapping
    public List<TaskResponse> openTasks() {
        return claims.openTasks();
    }

    @PostMapping("/{taskId}/complete")
    public ResponseEntity<Void> complete(@PathVariable String taskId, @Valid @RequestBody DecisionRequest decision) {
        claims.completeTask(taskId, decision.approved(), decision.comment());
        return ResponseEntity.noContent().build();
    }
}

# Camunda 7 Workflows

Written for: engineers who need to read, change or extend the BPMN processes.

## Overview

Camunda 7.24.0 runs **embedded** inside two services. Each uses the Spring Boot starter (`camunda-bpm-spring-boot-starter`), which deploys every `classpath*:processes/*.bpmn` file at startup.

| Process | Service | Database | Trigger | Human tasks |
|---|---|---|---|---|
| `claim-review` | claim-service | MySQL `claims` | Claim submitted (`POST /api/claims`) | Yes – `adjudicate` |
| `coverage-evaluation` | policy-service | PostgreSQL `policies` | Synchronous REST call from claim-service | No |

payment-service has no workflow engine.

Job execution is left at the Spring Boot default. All steps are synchronous, so no job executor is needed for the sample flows.

## Process: claim-review

File: `services/claim-service/src/main/resources/processes/claim-review.bpmn`

```
start ─▶ verifyPolicy ─▶ isCovered? ──yes──▶ markUnderReview ─▶ adjudicate (user task)
                             │                                        │
                             no                                 isApproved?
                             │                                 yes ──┴── no
                             ▼                                  │         │
                        markRejected ◀───────────────────────────┘         │
                             │                                            │
                             │         issuePayment ◀─────────────────────┘ (yes)
                             │              │
                             │          markPaid
                             ▼              ▼
                            end ◀───────── end
```

| Element | Type | Implementation | What it does |
|---|---|---|---|
| `verifyPolicy` | Service task | `${verifyPolicyDelegate}` | Calls policy-service; sets `coverageDecision`, `coverageReason` |
| `isCovered` | Exclusive gateway | `${coverageDecision == 'COVERED'}`, default → reject | Routes covered claims to review |
| `markUnderReview` | Service task | `${updateClaimStatusDelegate}`, `targetStatus=UNDER_REVIEW` | Updates claim row |
| `adjudicate` | User task | `candidateGroups="adjusters"` | Adjuster approves or rejects |
| `isApproved` | Exclusive gateway | `${approved == true}`, default → reject | Routes approvals to payment |
| `issuePayment` | Service task | `${issuePaymentDelegate}` | Calls payment-service; sets `paymentReference` |
| `markPaid` | Service task | `targetStatus=PAID` | Final status |
| `markRejected` | Service task | `targetStatus=REJECTED` | Final status for every rejection |

The process business key is the claim number (`CLM-XXXXXXXX`).

### Starting and completing

- Start: `ClaimService.submit` persists the claim, then calls `runtimeService.startProcessInstanceByKey("claim-review", claimNumber, variables)`.
- Task list: `ClaimService.openTasks` queries open tasks for the process and reads `claimId`, `claimNumber` and `claimAmount` from the task's variables.
- Complete: `ClaimService.completeTask` sets `approved` (Boolean) and `decisionComment`, then calls `taskService.complete`.

Because the delegates run inside the same transaction as the REST request, a failure in any step rolls the whole request back.

## Process: coverage-evaluation

File: `services/policy-service/src/main/resources/processes/coverage-evaluation.bpmn`

```
start ─▶ lookupPolicy ─▶ isActive? ──yes──▶ withinLimit? ──yes──▶ markCovered ─▶ end
                              │                    │
                              no                   no
                              ▼                    ▼
                        markInactive          markOverLimit ─▶ end
```

Started by `PolicyInternalController` with `createProcessInstanceByKey(...).executeWithVariablesInReturn()`. The result contains `coverageDecision`, `coverageReason` and `coverageLimit`, which become the HTTP response.

| Outcome | `coverageDecision` | `coverageReason` |
|---|---|---|
| Active policy, amount within limit | `COVERED` | `WITHIN_LIMIT` |
| Active policy, amount above limit | `NOT_COVERED` | `CLAIM_EXCEEDS_LIMIT` |
| Lapsed, expired or unknown policy | `NOT_COVERED` | `POLICY_INACTIVE_OR_NOT_FOUND` |

## Delegates

| Bean name | Service | Class | Responsibility |
|---|---|---|---|
| `verifyPolicyDelegate` | claim | `VerifyPolicyDelegate` | REST call to policy-service |
| `issuePaymentDelegate` | claim | `IssuePaymentDelegate` | REST call to payment-service |
| `updateClaimStatusDelegate` | claim | `UpdateClaimStatusDelegate` | Writes status, coverage reason and payment reference to the `claims` row |
| `policyLookupDelegate` | policy | `PolicyLookupDelegate` | Loads the policy; sets `policyFound`, `policyActive`, `coverageLimit` |
| `setCoverageDecisionDelegate` | policy | `SetCoverageDecisionDelegate` | Copies the `decision` and `reason` inputs to process variables |

Delegates are Spring beans, referenced from BPMN with `camunda:delegateExpression="${beanName}"`. Each one uses constructor injection, so it can call repositories and REST clients directly.

### Passing values to delegates

BPMN `camunda:inputOutput` inputs are local variables of the activity. Used for fixed values:

```xml
<serviceTask id="markPaid" camunda:delegateExpression="${updateClaimStatusDelegate}">
  <extensionElements>
    <camunda:inputOutput>
      <camunda:inputParameter name="targetStatus">PAID</camunda:inputParameter>
    </camunda:inputOutput>
  </extensionElements>
</serviceTask>
```

The delegate reads `execution.getVariable("targetStatus")`.

## Process variables

Names are shared in `insurance-common` (`CamundaVariables`) so Java and BPMN use the same keys.

| Variable | Type | Set by | Used by |
|---|---|---|---|
| `claimId` | Long | claim start | status updates |
| `claimNumber` | String | claim start | payment, task list |
| `policyNumber` | String | claim start | policy check |
| `claimAmount` | Double | claim start | policy check, payment |
| `claimant` | String | claim start | payee name |
| `coverageDecision` | String | policy check | `isCovered` gateway |
| `coverageReason` | String | policy check | claim row |
| `approved` | Boolean | task completion | `isApproved` gateway |
| `decisionComment` | String | task completion | informational |
| `paymentReference` | String | payment | claim row |

`claimAmount` is stored as a `Double` (a primitive Camunda supports natively). It is converted to `BigDecimal` at the REST boundary.

## Configuration

- **MySQL isolation**: must be `READ-COMMITTED` (`ENGINE-12019` otherwise).
- **History time-to-live**: each process sets `camunda:historyTimeToLive="P30D"`. Camunda 7.24 rejects models without one (`ENGINE-12018`).
- **Deployment pattern**: `camunda.bpm.deployment-resource-pattern: classpath*:processes/*.bpmn`.
- **Schema**: `camunda.bpm.database.schema-update: true`.

## Known issues and next steps

- The `adjudicate` task has `candidateGroups="adjusters"` but the Camunda identity service is not configured. Access is enforced by the `/api/tasks` role check instead.
- The BPMN files contain no diagram interchange (DI) section. They execute correctly but open in Camunda Modeler without a drawn layout. Add `bpmndi:BPMNDiagram` before sharing them with business users.
- The Camunda webapp (Cockpit / Tasklist) is not included. Inspect processes through the REST API or the database.
- Edit BPMN in Camunda Modeler, keep the IDs and `camunda:delegateExpression` bindings, and rebuild the service. The engine redeploys the new version on startup.

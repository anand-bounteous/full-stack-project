package com.insurance.claims.workflow.delegates;

import static com.insurance.common.process.CamundaVariables.CLAIMANT;
import static com.insurance.common.process.CamundaVariables.CLAIM_AMOUNT;
import static com.insurance.common.process.CamundaVariables.CLAIM_NUMBER;
import static com.insurance.common.process.CamundaVariables.PAYMENT_REFERENCE;

import com.insurance.claims.client.PaymentServiceClient;
import com.insurance.common.contract.PaymentRequest;
import com.insurance.common.contract.PaymentResponse;
import java.math.BigDecimal;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Component("issuePaymentDelegate")
public class IssuePaymentDelegate implements JavaDelegate {

    private final PaymentServiceClient paymentService;

    public IssuePaymentDelegate(PaymentServiceClient paymentService) {
        this.paymentService = paymentService;
    }

    @Override
    public void execute(DelegateExecution execution) {
        BigDecimal amount = BigDecimal.valueOf(((Number) execution.getVariable(CLAIM_AMOUNT)).doubleValue());
        PaymentResponse response = paymentService.issuePayment(new PaymentRequest(
                (String) execution.getVariable(CLAIM_NUMBER),
                amount,
                (String) execution.getVariable(CLAIMANT)));
        execution.setVariable(PAYMENT_REFERENCE, response.paymentReference());
    }
}

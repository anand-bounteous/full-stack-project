package com.insurance.payments.service;

import com.insurance.common.contract.PaymentRequest;
import com.insurance.common.contract.PaymentResponse;
import com.insurance.payments.domain.Payment;
import com.insurance.payments.domain.PaymentRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    static final String STATUS_COMPLETED = "COMPLETED";

    private final PaymentRepository payments;

    public PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    /** Idempotent per claim: a repeated request for the same claim returns the original payment. */
    @Transactional
    public PaymentResponse issue(PaymentRequest request) {
        Payment payment = payments.findByClaimNumber(request.claimNumber())
                .orElseGet(() -> payments.save(new Payment(
                        "PAY-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(),
                        request.claimNumber(),
                        request.amount(),
                        request.payeeName(),
                        STATUS_COMPLETED)));
        return new PaymentResponse(
                payment.getPaymentReference(),
                payment.getClaimNumber(),
                payment.getAmount(),
                payment.getStatus());
    }
}

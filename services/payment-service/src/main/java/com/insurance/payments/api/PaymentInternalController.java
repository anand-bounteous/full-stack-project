package com.insurance.payments.api;

import com.insurance.common.contract.PaymentRequest;
import com.insurance.common.contract.PaymentResponse;
import com.insurance.payments.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/payments")
public class PaymentInternalController {

    private final PaymentService payments;

    public PaymentInternalController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping
    public PaymentResponse create(@Valid @RequestBody PaymentRequest request) {
        return payments.issue(request);
    }
}

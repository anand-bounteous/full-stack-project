package com.insurance.claims.client;

import com.insurance.common.contract.PaymentRequest;
import com.insurance.common.contract.PaymentResponse;
import com.insurance.common.security.IamRequestSigner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Service-to-service call. The caller identity is this service's ECS task role (SigV4 via X-Iam-Auth). */
@Component
public class PaymentServiceClient {

    private final RestClient restClient;
    private final IamRequestSigner signer;

    public PaymentServiceClient(RestClient.Builder builder,
                                IamRequestSigner signer,
                                @Value("${services.payment.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.signer = signer;
    }

    public PaymentResponse issuePayment(PaymentRequest request) {
        return restClient.post()
                .uri("/internal/payments")
                .header(IamRequestSigner.HEADER, signer.buildHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PaymentResponse.class);
    }
}

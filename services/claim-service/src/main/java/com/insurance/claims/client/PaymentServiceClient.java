package com.insurance.claims.client;

import com.insurance.common.client.ServiceTokenProvider;
import com.insurance.common.contract.PaymentRequest;
import com.insurance.common.contract.PaymentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentServiceClient {

    private final RestClient restClient;
    private final ServiceTokenProvider tokens;

    public PaymentServiceClient(RestClient.Builder builder,
                                ServiceTokenProvider tokens,
                                @Value("${services.payment.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.tokens = tokens;
    }

    public PaymentResponse issuePayment(PaymentRequest request) {
        return restClient.post()
                .uri("/internal/payments")
                .headers(h -> h.setBearerAuth(tokens.getAccessToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PaymentResponse.class);
    }
}

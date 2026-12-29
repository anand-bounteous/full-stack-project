package com.insurance.claims.client;

import com.insurance.common.client.ServiceTokenProvider;
import com.insurance.common.contract.PolicyCoverageRequest;
import com.insurance.common.contract.PolicyCoverageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PolicyServiceClient {

    private final RestClient restClient;
    private final ServiceTokenProvider tokens;

    public PolicyServiceClient(RestClient.Builder builder,
                               ServiceTokenProvider tokens,
                               @Value("${services.policy.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.tokens = tokens;
    }

    public PolicyCoverageResponse evaluateCoverage(PolicyCoverageRequest request) {
        return restClient.post()
                .uri("/internal/policies/coverage-evaluations")
                .headers(h -> h.setBearerAuth(tokens.getAccessToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PolicyCoverageResponse.class);
    }
}

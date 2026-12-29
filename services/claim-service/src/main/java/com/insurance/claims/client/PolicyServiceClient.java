package com.insurance.claims.client;

import com.insurance.common.contract.PolicyCoverageRequest;
import com.insurance.common.contract.PolicyCoverageResponse;
import com.insurance.common.security.IamRequestSigner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Service-to-service call. The caller identity is this service's ECS task role (SigV4 via X-Iam-Auth). */
@Component
public class PolicyServiceClient {

    private final RestClient restClient;
    private final IamRequestSigner signer;

    public PolicyServiceClient(RestClient.Builder builder,
                               IamRequestSigner signer,
                               @Value("${services.policy.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.signer = signer;
    }

    public PolicyCoverageResponse evaluateCoverage(PolicyCoverageRequest request) {
        return restClient.post()
                .uri("/internal/policies/coverage-evaluations")
                .header(IamRequestSigner.HEADER, signer.buildHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PolicyCoverageResponse.class);
    }
}

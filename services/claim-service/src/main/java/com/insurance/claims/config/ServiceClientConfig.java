package com.insurance.claims.config;

import com.insurance.common.client.ServiceTokenProvider;
import com.insurance.common.web.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ServiceClientConfig {

    /** Obtains client-credentials tokens from this same service's authorization server. */
    @Bean
    ServiceTokenProvider serviceTokenProvider(RestClient.Builder builder,
                                              @Value("${auth.issuer}") String issuer,
                                              @Value("${service.auth.client-id}") String clientId,
                                              @Value("${service.auth.client-secret}") String clientSecret,
                                              @Value("${service.auth.scope}") String scope) {
        return new ServiceTokenProvider(builder, issuer + "/oauth2/token", clientId, clientSecret, scope);
    }

    /** Forwards the inbound correlation id on every outbound REST call. */
    @Bean
    RestClientCustomizer correlationIdCustomizer() {
        return builder -> builder.requestInterceptor((request, body, execution) -> {
            String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
            if (correlationId != null) {
                request.getHeaders().set(CorrelationIdFilter.HEADER, correlationId);
            }
            return execution.execute(request, body);
        });
    }
}

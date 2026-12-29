package com.insurance.common.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(IamSecurityProperties.class)
public class IamSecurityConfiguration {

    @Bean
    IamRequestVerifier iamRequestVerifier() {
        return new IamRequestVerifier();
    }

    @Bean
    IamRequestSigner iamRequestSigner() {
        return IamRequestSigner.fromDefaultCredentialChain();
    }
}

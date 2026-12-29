package com.insurance.common.security;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

final class IamRequestVerifierCheck {

    private IamRequestVerifierCheck() {
    }

    static void assertEnvelopeCarriesSessionToken(String header) {
        String json = new String(Base64.getUrlDecoder().decode(header), StandardCharsets.UTF_8);
        assertTrue(json.contains("\"x-amz-security-token\":\"TOKEN\""), json);
        assertTrue(json.contains("\"authorization\":\"AWS4-HMAC-SHA256 Credential=AKIDEXAMPLE/20150830/us-east-1/sts/aws4_request"), json);
    }
}

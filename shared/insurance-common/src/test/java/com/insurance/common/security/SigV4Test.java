package com.insurance.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.insurance.common.security.SigV4.Credentials;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SigV4Test {

    /** AWS SigV4 test suite: get-vanilla (https://docs.aws.amazon.com/general/latest/gr/signature-v4-test-suite.html). */
    @Test
    void matchesAwsGetVanillaTestVector() {
        Map<String, String> out = SigV4.sign("GET", URI.create("https://example.amazonaws.com/"), Map.of(),
                new byte[0],
                new Credentials("AKIDEXAMPLE", "wJalrXUtnFEMI/K7MDENG+bPxRfiCYEXAMPLEKEY", null),
                "us-east-1", "service", Instant.parse("2015-08-30T12:36:00Z"));

        assertEquals("AWS4-HMAC-SHA256 Credential=AKIDEXAMPLE/20150830/us-east-1/service/aws4_request, "
                + "SignedHeaders=host;x-amz-date, "
                + "Signature=5fa00fa31553b73ebf1942676e86291e8372ff2a2260956d9b8aae1d763fbf31",
                out.get("Authorization"));
        assertEquals("20150830T123600Z", out.get("X-Amz-Date"));
    }

    @Test
    void signsStsGetCallerIdentityEnvelope() {
        IamRequestSigner signer = new IamRequestSigner(() ->
                new Credentials("AKIDEXAMPLE", "wJalrXUtnFEMI/K7MDENG+bPxRfiCYEXAMPLEKEY", "TOKEN"));
        String header = signer.buildHeader(Instant.parse("2015-08-30T12:36:00Z"));
        IamRequestVerifierCheck.assertEnvelopeCarriesSessionToken(header);
    }
}

package com.insurance.common.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

/**
 * Builds the X-Iam-Auth header: a SigV4-signed sts:GetCallerIdentity request, base64url-encoded.
 * The receiving service replays the signed request to STS, which proves who signed it.
 * Used by the browser-equivalent flow for services (MS2MS) and by the UI (see ui/src/iam.js).
 */
public class IamRequestSigner {

    public static final String HEADER = "X-Iam-Auth";
    public static final URI STS_ENDPOINT = URI.create("https://sts.amazonaws.com/");
    public static final String STS_REGION = "us-east-1";
    public static final String STS_BODY = "Action=GetCallerIdentity&Version=2011-06-15";
    static final String CONTENT_TYPE = "application/x-www-form-urlencoded; charset=utf-8";

    private final Supplier<SigV4.Credentials> credentials;
    private final ObjectMapper json = new ObjectMapper();

    public IamRequestSigner(Supplier<SigV4.Credentials> credentials) {
        this.credentials = credentials;
    }

    /** Uses the standard AWS credential chain: env vars, ~/.aws, or the ECS task role. */
    public static IamRequestSigner fromDefaultCredentialChain() {
        DefaultCredentialsProvider provider = DefaultCredentialsProvider.builder().build();
        return new IamRequestSigner(() -> toCredentials(provider.resolveCredentials()));
    }

    static SigV4.Credentials toCredentials(AwsCredentials credentials) {
        String token = credentials instanceof AwsSessionCredentials session ? session.sessionToken() : null;
        return new SigV4.Credentials(credentials.accessKeyId(), credentials.secretAccessKey(), token);
    }

    public String buildHeader() {
        return buildHeader(Instant.now());
    }

    public String buildHeader(Instant now) {
        Map<String, String> signed = SigV4.sign("POST", STS_ENDPOINT,
                Map.of("Content-Type", CONTENT_TYPE),
                STS_BODY.getBytes(StandardCharsets.UTF_8),
                credentials.get(), STS_REGION, "sts", now);

        Map<String, String> envelope = new LinkedHashMap<>();
        envelope.put("authorization", signed.get("Authorization"));
        envelope.put("x-amz-date", signed.get("X-Amz-Date"));
        envelope.put("content-type", CONTENT_TYPE);
        if (signed.containsKey("X-Amz-Security-Token")) {
            envelope.put("x-amz-security-token", signed.get("X-Amz-Security-Token"));
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(toJson(envelope));
    }

    private byte[] toJson(Map<String, String> map) {
        try {
            return json.writeValueAsBytes(map);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot encode IAM envelope", e);
        }
    }
}

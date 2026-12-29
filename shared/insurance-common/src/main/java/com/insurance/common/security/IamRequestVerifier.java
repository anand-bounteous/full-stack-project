package com.insurance.common.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verifies X-Iam-Auth headers by replaying the signed sts:GetCallerIdentity request to AWS STS.
 * STS only answers if the signature is valid, so a successful answer proves the caller's identity.
 * Replays are limited by a 5-minute signature age window; results are cached per header for 60 seconds.
 */
public class IamRequestVerifier {

    static final Duration MAX_SIGNATURE_AGE = Duration.ofMinutes(5);
    static final Duration CACHE_TTL = Duration.ofSeconds(60);
    private static final int CACHE_LIMIT = 10_000;
    private static final List<String> ALLOWED_HEADERS =
            List.of("authorization", "x-amz-date", "content-type", "x-amz-security-token");
    private static final DateTimeFormatter AMZ_DATE = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final Pattern ARN_TAG = Pattern.compile("<Arn>([^<]+)</Arn>");

    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper();
    private final Clock clock;
    private final Map<String, CachedIdentity> cache = new ConcurrentHashMap<>();

    public IamRequestVerifier() {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(), Clock.systemUTC());
    }

    IamRequestVerifier(HttpClient http, Clock clock) {
        this.http = http;
        this.clock = clock;
    }

    public IamCallerIdentity verify(String headerValue) {
        if (headerValue == null || headerValue.isBlank()) {
            throw new InvalidIamAuthException("Missing " + IamRequestSigner.HEADER + " header");
        }
        CachedIdentity cached = cache.get(headerValue);
        if (cached != null && cached.expiresAt().isAfter(clock.instant())) {
            return cached.identity();
        }

        Map<String, String> headers = decodeEnvelope(headerValue);
        checkSignatureAge(headers.get("x-amz-date"));
        IamCallerIdentity identity = IamCallerIdentity.fromArn(callSts(headers));

        if (cache.size() >= CACHE_LIMIT) {
            cache.clear();
        }
        cache.put(headerValue, new CachedIdentity(identity, clock.instant().plus(CACHE_TTL)));
        return identity;
    }

    private Map<String, String> decodeEnvelope(String headerValue) {
        try {
            byte[] raw = Base64.getUrlDecoder().decode(headerValue.trim());
            Map<String, String> parsed = json.readValue(raw, new TypeReference<Map<String, String>>() {
            });
            Map<String, String> headers = new java.util.HashMap<>();
            parsed.forEach((k, v) -> {
                String name = k.toLowerCase(java.util.Locale.ROOT);
                if (ALLOWED_HEADERS.contains(name)) {
                    headers.put(name, v);
                }
            });
            if (!headers.containsKey("authorization") || !headers.containsKey("x-amz-date")
                    || !headers.containsKey("content-type")) {
                throw new InvalidIamAuthException("IAM envelope is missing required headers");
            }
            return headers;
        } catch (IOException | IllegalArgumentException e) {
            throw new InvalidIamAuthException("IAM envelope is not valid base64url JSON");
        }
    }

    private void checkSignatureAge(String amzDate) {
        Instant signedAt;
        try {
            signedAt = LocalDateTime.parse(amzDate, AMZ_DATE).toInstant(ZoneOffset.UTC);
        } catch (RuntimeException e) {
            throw new InvalidIamAuthException("Invalid X-Amz-Date");
        }
        Duration age = Duration.between(signedAt, clock.instant()).abs();
        if (age.compareTo(MAX_SIGNATURE_AGE) > 0) {
            throw new InvalidIamAuthException("IAM signature is too old or from the future");
        }
    }

    private String callSts(Map<String, String> headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder(IamRequestSigner.STS_ENDPOINT)
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(IamRequestSigner.STS_BODY));
        headers.forEach(request::header);

        try {
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new InvalidIamAuthException("STS rejected the IAM signature (HTTP " + response.statusCode() + ")");
            }
            Matcher matcher = ARN_TAG.matcher(response.body());
            if (!matcher.find()) {
                throw new InvalidIamAuthException("STS response did not contain an ARN");
            }
            return matcher.group(1);
        } catch (IOException e) {
            throw new InvalidIamAuthException("Could not reach STS to verify the IAM signature");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InvalidIamAuthException("Interrupted while verifying the IAM signature");
        }
    }

    private record CachedIdentity(IamCallerIdentity identity, Instant expiresAt) {
    }
}

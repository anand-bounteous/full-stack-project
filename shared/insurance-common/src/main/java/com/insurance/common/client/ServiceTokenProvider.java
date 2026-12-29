package com.insurance.common.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Obtains and caches OAuth2 client-credentials access tokens for service-to-service calls.
 * Tokens are refreshed 30 seconds before they expire.
 */
public class ServiceTokenProvider {

    private static final long REFRESH_MARGIN_SECONDS = 30;

    private final RestClient restClient;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private final String scope;
    private volatile CachedToken cached;

    public ServiceTokenProvider(RestClient.Builder builder, String tokenUri,
                                String clientId, String clientSecret, String scope) {
        this.restClient = builder.build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.scope = scope;
    }

    public String getAccessToken() {
        CachedToken current = cached;
        if (needsRefresh(current)) {
            synchronized (this) {
                current = cached;
                if (needsRefresh(current)) {
                    current = fetchToken();
                    cached = current;
                }
            }
        }
        return current.value();
    }

    private boolean needsRefresh(CachedToken token) {
        return token == null || token.expiresAt().isBefore(Instant.now().plusSeconds(REFRESH_MARGIN_SECONDS));
    }

    private CachedToken fetchToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("scope", scope);

        TokenResponse body = restClient.post()
                .uri(tokenUri)
                .headers(h -> h.setBasicAuth(clientId, clientSecret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);

        if (body == null || body.accessToken() == null) {
            throw new IllegalStateException("Token endpoint returned no access token for client " + clientId);
        }
        return new CachedToken(body.accessToken(), Instant.now().plusSeconds(body.expiresIn()));
    }

    private record CachedToken(String value, Instant expiresAt) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TokenResponse(@JsonProperty("access_token") String accessToken,
                                @JsonProperty("expires_in") long expiresIn) {
    }
}

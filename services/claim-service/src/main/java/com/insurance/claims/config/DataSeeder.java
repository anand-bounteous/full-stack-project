package com.insurance.claims.config;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.stereotype.Component;

/**
 * Idempotent seed of demo users and OAuth clients into the MySQL-backed authorization server.
 *  - alice (ROLE_CLAIMANT) and bob (ROLE_ADJUSTER), password "password"
 *  - claims-ui: public PKCE client for the React UI
 *  - claim-service: confidential client for service-to-service calls
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final String DEMO_PASSWORD = "password";

    private final UserDetailsManager users;
    private final RegisteredClientRepository clients;
    private final PasswordEncoder passwordEncoder;
    private final String uiRedirectUri;
    private final String serviceClientSecret;

    public DataSeeder(UserDetailsManager users,
                      RegisteredClientRepository clients,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.ui.redirect-uri}") String uiRedirectUri,
                      @Value("${service.auth.client-secret}") String serviceClientSecret) {
        this.users = users;
        this.clients = clients;
        this.passwordEncoder = passwordEncoder;
        this.uiRedirectUri = uiRedirectUri;
        this.serviceClientSecret = serviceClientSecret;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedUser("alice", "CLAIMANT");
        seedUser("bob", "ADJUSTER");
        seedUiClient();
        seedServiceClient();
    }

    private void seedUser(String username, String role) {
        if (!users.userExists(username)) {
            users.createUser(User.withUsername(username)
                    .password(passwordEncoder.encode(DEMO_PASSWORD))
                    .roles(role)
                    .build());
        }
    }

    private void seedUiClient() {
        if (clients.findByClientId("claims-ui") == null) {
            clients.save(RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId("claims-ui")
                    .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .redirectUri(uiRedirectUri)
                    .scope("claims.read")
                    .scope("claims.write")
                    .clientSettings(ClientSettings.builder().requireProofKey(true).build())
                    .build());
        }
    }

    private void seedServiceClient() {
        if (clients.findByClientId("claim-service") == null) {
            clients.save(RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId("claim-service")
                    .clientSecret(passwordEncoder.encode(serviceClientSecret))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .scope("policies.evaluate")
                    .scope("payments.create")
                    .build());
        }
    }
}

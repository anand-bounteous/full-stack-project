package com.insurance.common.security;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.authentication.AbstractAuthenticationToken;

/**
 * Maps both OAuth2 scopes (SCOPE_claims.read, ...) and a custom "roles" claim (ROLE_ADJUSTER, ...)
 * from the access token into Spring Security authorities.
 */
public class InsuranceJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String ROLES_CLAIM = "roles";

    private final JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new HashSet<>(scopeConverter.convert(jwt));
        Object roles = jwt.getClaim(ROLES_CLAIM);
        if (roles instanceof Collection<?> values) {
            values.forEach(role -> authorities.add(new SimpleGrantedAuthority(String.valueOf(role))));
        }
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }
}

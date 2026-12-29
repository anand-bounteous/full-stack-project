package com.insurance.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates requests carrying X-Iam-Auth. Not a @Component: each service adds it to its own
 * security chain so Spring Boot does not also register it as a servlet filter.
 *
 * Responses: no header -> passes through (the chain then denies if authentication is required);
 * invalid signature -> 401; account or principal not allowed -> 403.
 */
public class IamAuthenticationFilter extends OncePerRequestFilter {

    private final IamRequestVerifier verifier;
    private final IamSecurityProperties properties;

    public IamAuthenticationFilter(IamRequestVerifier verifier, IamSecurityProperties properties) {
        this.verifier = verifier;
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(IamRequestSigner.HEADER);
        if (header == null) {
            chain.doFilter(request, response);
            return;
        }

        IamCallerIdentity caller;
        try {
            caller = verifier.verify(header);
        } catch (InvalidIamAuthException e) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, e.getMessage());
            return;
        }

        if (properties.accountId() == null || !properties.accountId().equals(caller.accountId())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Caller account is not allowed");
            return;
        }

        List<GrantedAuthority> authorities = properties.authoritiesFor(caller.principalName()).stream()
                .map(a -> (GrantedAuthority) new SimpleGrantedAuthority(a))
                .toList();
        if (authorities.isEmpty()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Principal is not authorised for this service");
            return;
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(caller.principalName(), null, authorities));
        SecurityContextHolder.setContext(context);
        chain.doFilter(request, response);
    }
}

package com.insurance.claims.api;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets the UI confirm the signed-in IAM user and learn their roles. */
@RestController
public class MeController {

    public record Me(String username, List<String> roles) {
    }

    @GetMapping("/api/me")
    public Me me(Authentication auth) {
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .toList();
        return new Me(auth.getName(), roles);
    }
}

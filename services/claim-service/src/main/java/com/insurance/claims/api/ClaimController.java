package com.insurance.claims.api;

import com.insurance.claims.api.dto.ClaimDtos.ClaimResponse;
import com.insurance.claims.api.dto.ClaimDtos.SubmitClaimRequest;
import com.insurance.claims.service.ClaimService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private static final SimpleGrantedAuthority ADJUSTER = new SimpleGrantedAuthority("ROLE_ADJUSTER");

    private final ClaimService claims;

    public ClaimController(ClaimService claims) {
        this.claims = claims;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse submit(Authentication auth, @Valid @RequestBody SubmitClaimRequest request) {
        return claims.submit(auth.getName(), request);
    }

    @GetMapping
    public List<ClaimResponse> list(Authentication auth) {
        return claims.list(auth.getName(), isAdjuster(auth));
    }

    @GetMapping("/{claimNumber}")
    public ClaimResponse get(Authentication auth, @PathVariable String claimNumber) {
        return claims.get(auth.getName(), isAdjuster(auth), claimNumber);
    }

    private static boolean isAdjuster(Authentication auth) {
        return auth.getAuthorities().contains(ADJUSTER);
    }
}

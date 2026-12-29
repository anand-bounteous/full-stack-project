package com.insurance.claims.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Optional<Claim> findByClaimNumber(String claimNumber);

    List<Claim> findByClaimantOrderByCreatedAtDesc(String claimant);

    List<Claim> findAllByOrderByCreatedAtDesc();
}

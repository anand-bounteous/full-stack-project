package com.insurance.common.security;

import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration under security.iam:
 *  - accountId:  the AWS account callers must belong to (missing = every caller is rejected)
 *  - principals: IAM user name or ECS task role name -> authorities (e.g. ROLE_ADJUSTER, SVC_CLAIM)
 */
@ConfigurationProperties(prefix = "security.iam")
public record IamSecurityProperties(String accountId, Map<String, List<String>> principals) {

    public IamSecurityProperties {
        principals = principals == null ? Map.of() : principals;
    }

    public List<String> authoritiesFor(String principalName) {
        return principals.getOrDefault(principalName, List.of());
    }
}

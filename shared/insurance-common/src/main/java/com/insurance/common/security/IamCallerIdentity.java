package com.insurance.common.security;

/**
 * The caller as STS reports it.
 *  - IAM user:  arn:aws:iam::123456789012:user/alice          -> principalName "alice"
 *  - ECS task:  arn:aws:sts::123456789012:assumed-role/role/…  -> principalName "role"
 */
public record IamCallerIdentity(String arn, String accountId, String principalName) {

    public static IamCallerIdentity fromArn(String arn) {
        String[] parts = arn.split(":", 6);
        if (parts.length != 6) {
            throw new InvalidIamAuthException("Unexpected caller ARN format");
        }
        String accountId = parts[4];
        String resource = parts[5];

        String name;
        if (resource.startsWith("user/")) {
            name = resource.substring(resource.lastIndexOf('/') + 1);
        } else if (resource.startsWith("assumed-role/")) {
            name = resource.split("/")[1];
        } else {
            name = resource;
        }
        return new IamCallerIdentity(arn, accountId, name);
    }
}

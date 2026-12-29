# Security

Written for: engineers who need to understand how users and services are authenticated and authorised.

## Overview

Identity is AWS IAM everywhere. There is no authorization server and no OAuth 2.0 or JWT.

| Concern | Mechanism | Where |
|---|---|---|
| UI user authentication | IAM user access key; the browser signs each request with SigV4 | `ui/src/iam.js`, `ui/src/session.js` |
| Request verification | Replay of the signed `sts:GetCallerIdentity` request to AWS STS | `IamRequestVerifier` (insurance-common) |
| Service-to-service (MS2MS) | Each service signs calls with its ECS task role | `IamRequestSigner` (insurance-common) |
| Authorisation | IAM principal name → authorities, configured per service | `security.iam.principals` in each `application.yml` |
| Account boundary | Caller's account must equal `security.iam.account-id` | `IamAuthenticationFilter` |

## How a request is authenticated

Every protected request carries one header, `X-Iam-Auth`. Its value is a base64url-encoded JSON object with the signed headers of a `POST https://sts.amazonaws.com/` request whose body is `Action=GetCallerIdentity&Version=2011-06-15`:

```json
{
  "authorization": "AWS4-HMAC-SHA256 Credential=AKIA…/20260101/us-east-1/sts/aws4_request, SignedHeaders=…, Signature=…",
  "x-amz-date": "20260101T120000Z",
  "content-type": "application/x-www-form-urlencoded; charset=utf-8",
  "x-amz-security-token": "…  (only for temporary credentials)"
}
```

The receiving service (`IamRequestVerifier`):

1. Decodes the envelope and keeps only the four allowed headers.
2. Rejects the request with 401 if `X-Amz-Date` is more than 5 minutes away from the server clock. This limits replay.
3. Replays the request to STS, with the body fixed to `GetCallerIdentity`. STS returns 200 with the caller's ARN only if the signature is valid. Any other answer gives 401.
4. Parses the ARN (see below) and caches the result for 60 seconds, keyed by the header value.

Because the body and endpoint are fixed by the verifier, a captured header can only be used to learn an identity, not to call other STS actions.

### ARN to principal name

| Caller | ARN | Principal name |
|---|---|---|
| IAM user `alice` | `arn:aws:iam::123456789012:user/insurance-claims/alice` | `alice` (last path segment) |
| ECS task of claim-service | `arn:aws:sts::123456789012:assumed-role/insurance-claims-claim-service-task/<task-id>` | `insurance-claims-claim-service-task` |

## Authorisation

`IamAuthenticationFilter` then:

- returns **403** if the caller's account is not `security.iam.account-id` (or the account is unset);
- returns **403** if the principal has no entry in `security.iam.principals`;
- otherwise sets the principal's authorities (for example `ROLE_ADJUSTER`, `SVC_CLAIM`) on the request.

Endpoint rules are then applied by Spring Security:

| Service | Endpoint | Rule |
|---|---|---|
| claim-service | `/api/me` | any mapped principal |
| claim-service | `/api/claims/**` | `ROLE_CLAIMANT` or `ROLE_ADJUSTER`; claimants see only their own claims |
| claim-service | `/api/tasks/**` | `ROLE_ADJUSTER` |
| policy-service | `/internal/**` | `SVC_CLAIM` |
| payment-service | `/internal/**` | `SVC_CLAIM` |

A missing or invalid `X-Iam-Auth` on a protected endpoint returns **401**.

### Configured principals

| Service | `security.iam.principals` |
|---|---|
| claim-service | `alice: [ROLE_CLAIMANT]`, `bob: [ROLE_ADJUSTER]` |
| policy-service | `insurance-claims-claim-service-task: [SVC_CLAIM]` |
| payment-service | `insurance-claims-claim-service-task: [SVC_CLAIM]` |

Principal names are case-sensitive. For local runs, add your own IAM user name to the policy and payment services (see the module READMEs).

## Service-to-service (MS2MS)

Services do not share secrets. `IamRequestSigner` builds the same envelope as the UI, using the credentials from the AWS default chain: on ECS, the task role; locally, your environment or `~/.aws`.

Outbound calls from claim-service are made by `PolicyServiceClient` and `PaymentServiceClient`, which set the `X-Iam-Auth` header on each request.

## Browser credentials

The UI takes an IAM user's access key ID and secret (and session token if temporary) and keeps them in `sessionStorage` for the current tab. This is the sample's simplest way to meet the "IAM user sign-in" requirement. It is not production practice:

- long-lived keys in a browser can be read by any script running on the page;
- the secret is visible to anyone who can use the browser profile.

For production, put a federation layer in front of the UI (for example Amazon Cognito identity pools, or IAM Identity Center with short-lived role credentials) so the browser only ever holds temporary credentials.

## Verification

- The SigV4 signer is checked against AWS's published `get-vanilla` test vector (`shared/insurance-common/src/test`).
- The browser signer produced the same signature as the Java signer for the same request and time, including a session token.
- Live STS verification needs AWS credentials and is not part of the automated tests.

## Hardening before real use

- Move from browser-held IAM keys to temporary credentials (see above).
- Replace the static `security.iam.principals` map with a lookup of IAM group membership or tags, so role changes do not need a redeploy.
- Restrict the ALB ingress to the CloudFront origin-facing prefix list (the Terraform allows 0.0.0.0/0 for the sample).
- Keep database passwords out of plain ECS environment variables; use Secrets Manager or SSM parameters with ECS `secrets`.
- If the threat model requires it, add server-side nonce tracking to the 5-minute replay window.

# Infrastructure (AWS, Terraform)

Written for: engineers deploying the platform to AWS for the first time.

Terraform lives in `infra/terraform/`. It was checked with `terraform validate` (Terraform 1.17, AWS provider 5.x). It has not been applied to an AWS account from this repository.

## What it creates

| Area | Resources |
|---|---|
| Network | VPC (`10.20.0.0/16`), 2 public and 2 private subnets, internet gateway, public route table |
| Security groups | ALB (port 80 from the internet), ECS tasks (8080 from ALB, 8080–8083 within the group), databases (3306 and 5432 from ECS only) |
| Databases | RDS MySQL 8.0 `claims`, RDS MySQL 8.0 `payments`, RDS PostgreSQL 16 `policies`. MySQL instances use a parameter group with `READ-COMMITTED`. |
| Containers | ECR repositories `insurance-claims/<service>`; ECS Fargate cluster; task definitions and services for the three services |
| Service discovery | Cloud Map private namespace `insurance-claims.internal`, so `policy-service.insurance-claims.internal` resolves inside the VPC |
| IAM | One ECS **task role** per service (`insurance-claims-<service>-task`); one task execution role; IAM users `alice` and `bob` (UI users, no access keys) |
| Edge | ALB (`/api/*` target, claim-service only); S3 bucket for the UI with CloudFront origin access control; CloudFront distribution serving S3 for `/*` and the ALB for `/api/*` |
| Logs | CloudWatch log groups, 30-day retention |

## Authentication wiring

- **UI users** sign in with an IAM access key. The UI signs requests with SigV4 and sends `X-Iam-Auth`. Create keys after apply:
  ```bash
  aws iam create-access-key --user-name alice
  aws iam create-access-key --user-name bob
  ```
  Terraform does not create access keys, so no secrets end up in state.
- **Service-to-service**: claim-service's task role is the principal `insurance-claims-claim-service-task`. policy-service and payment-service accept that principal as `SVC_CLAIM`. The principal name is hard-coded in their `application.yml`, so keep `name` at its default (`insurance-claims`) or update the configuration to match.
- **Account**: each service receives `AWS_ACCOUNT_ID` from `data.aws_caller_identity`, so only callers from the deployment account are accepted.

## Deploy steps

1. Create the state backend you want (the configuration uses local state by default).
2. Set the database password and deploy:
   ```bash
   cd infra/terraform
   cp terraform.tfvars.example terraform.tfvars
   export TF_VAR_db_password='<strong-password>'
   terraform init
   terraform apply
   ```
3. Build and push the three service images to the ECR repositories in the outputs (`docker build -f services/<name>/Dockerfile .` from the repository root).
4. Build the UI with same-origin settings and upload it:
   ```bash
   cd ui && VITE_API_BASE= VITE_AUTH_BASE= npm run build
   aws s3 sync dist/ s3://$(terraform -chdir=../infra/terraform output -raw ui_bucket_name)/ --delete
   ```
5. Open the `ui_url` output, sign in with an IAM user's keys.

## Things to change before production

- **Secrets**: `db_password` is passed to ECS as a plain environment variable. Move it to Secrets Manager (ECS `secrets`).
- **ALB**: HTTP only, open to 0.0.0.0/0. Add an ACM certificate and HTTPS, and restrict ingress to the CloudFront prefix list.
- **Databases**: single-AZ, no read replicas, `db.t4g.micro`. Enable Multi-AZ and raise the instance class.
- **Tasks**: public subnets with public IPs (no NAT). Move to private subnets with a NAT gateway or VPC endpoints.
- **State**: add an S3 backend with locking.
- **Principals**: the mapping lives in each service's `application.yml`. Consider moving it to a parameter store so roles change without a redeploy.

output "ui_url" {
  description = "Public URL of the React UI and API (CloudFront)."
  value       = "https://${aws_cloudfront_distribution.ui.domain_name}"
}

output "ui_bucket_name" {
  description = "S3 bucket for the built UI (ui/dist)."
  value       = aws_s3_bucket.ui.bucket
}

output "ecr_repositories" {
  description = "ECR repository URLs keyed by service name."
  value       = { for k, repo in aws_ecr_repository.service : k => repo.repository_url }
}

output "database_endpoints" {
  description = "RDS endpoints keyed by database name."
  value       = { for k, db in aws_db_instance.service : k => db.address }
}

output "task_role_arns" {
  description = "ECS task role ARNs. A service's role name is the principal used in security.iam.principals."
  value       = { for k, role in aws_iam_role.task : k => role.arn }
}

output "ui_iam_users" {
  description = "IAM users to create access keys for (aws iam create-access-key --user-name <name>)."
  value       = { for k, user in aws_iam_user.ui : k => user.arn }
}

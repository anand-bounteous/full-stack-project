variable "aws_region" {
  description = "AWS region for all resources."
  type        = string
  default     = "ap-south-1"
}

variable "environment" {
  description = "Deployment environment name (dev, staging, prod)."
  type        = string
  default     = "dev"
}

variable "name" {
  description = "Resource name prefix. Task role names derive from it: <name>-<service>-task."
  type        = string
  default     = "insurance-claims"
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC."
  type        = string
  default     = "10.20.0.0/16"
}

variable "image_tag" {
  description = "Container image tag pushed to each ECR repository."
  type        = string
  default     = "latest"
}

variable "service_desired_count" {
  description = "Number of tasks per ECS service."
  type        = number
  default     = 1
}

variable "db_instance_class" {
  description = "RDS instance class for all three databases."
  type        = string
  default     = "db.t4g.micro"
}

variable "db_password" {
  description = "Password for the three RDS users. Supply via TF_VAR_db_password. Move to Secrets Manager for production."
  type        = string
  sensitive   = true
}

variable "app_users" {
  description = "IAM users that sign in to the UI, mapped to their application role (documentation; roles are set in claim-service configuration)."
  type        = map(string)
  default = {
    alice = "ROLE_CLAIMANT"
    bob   = "ROLE_ADJUSTER"
  }
}

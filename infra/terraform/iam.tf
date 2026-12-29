# ---------------------------------------------------------------------------
# IAM
#
# 1. UI users: IAM users whose access keys the UI uses to sign requests (X-Iam-Auth).
#    Their roles are configured in claim-service (security.iam.principals).
#    Keys are NOT created here, so no secrets end up in Terraform state. Create them with:
#      aws iam create-access-key --user-name alice
#    STS GetCallerIdentity needs no permissions, so these users need no attached policies.
#
# 2. Service-to-service (MS2MS): one ECS task role per service. Each service signs its
#    outbound calls with its task credentials. The receiver checks the caller's role name
#    against security.iam.principals. No shared secrets are used.
# ---------------------------------------------------------------------------

resource "aws_iam_user" "ui" {
  for_each = var.app_users

  name = each.key
  path = "/insurance-claims/"

  tags = { app_role = each.value }
}

data "aws_iam_policy_document" "ecs_tasks_assume" {
  statement {
    actions = ["sts:AssumeRole"]

    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "task" {
  for_each = local.services

  name               = "${var.name}-${each.key}-task"
  assume_role_policy = data.aws_iam_policy_document.ecs_tasks_assume.json
}

resource "aws_iam_role" "task_execution" {
  name               = "${var.name}-task-execution"
  assume_role_policy = data.aws_iam_policy_document.ecs_tasks_assume.json
}

resource "aws_iam_role_policy_attachment" "task_execution" {
  role       = aws_iam_role.task_execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

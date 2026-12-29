# ---------------------------------------------------------------------------
# Container registry, cluster, service discovery and the three Fargate services
# ---------------------------------------------------------------------------

locals {
  public_origin = "https://${aws_cloudfront_distribution.ui.domain_name}"

  services = {
    "claim-service" = {
      port   = 8080
      cpu    = 512
      memory = 1024
      env = {
        MYSQL_HOST          = aws_db_instance.service["claims"].address
        MYSQL_PORT          = "3306"
        CLAIMS_DB_USER      = "claims"
        CLAIMS_DB_PASSWORD  = var.db_password
        AWS_ACCOUNT_ID      = data.aws_caller_identity.current.account_id
        UI_ORIGINS          = local.public_origin
        POLICY_SERVICE_URL  = "http://policy-service.${var.name}.internal:8082"
        PAYMENT_SERVICE_URL = "http://payment-service.${var.name}.internal:8083"
      }
    }
    "policy-service" = {
      port   = 8082
      cpu    = 256
      memory = 512
      env = {
        POSTGRES_HOST     = aws_db_instance.service["policies"].address
        POSTGRES_PORT     = "5432"
        POSTGRES_DB       = "policies"
        POSTGRES_USER     = "policies"
        POSTGRES_PASSWORD = var.db_password
        AWS_ACCOUNT_ID    = data.aws_caller_identity.current.account_id
      }
    }
    "payment-service" = {
      port   = 8083
      cpu    = 256
      memory = 512
      env = {
        MYSQL_HOST           = aws_db_instance.service["payments"].address
        MYSQL_PORT           = "3306"
        PAYMENTS_DB_USER     = "payments"
        PAYMENTS_DB_PASSWORD = var.db_password
        AWS_ACCOUNT_ID       = data.aws_caller_identity.current.account_id
      }
    }
  }
}

resource "aws_ecr_repository" "service" {
  for_each = local.services

  name                 = "${var.name}/${each.key}"
  image_tag_mutability = "MUTABLE"
  force_delete         = var.environment != "prod"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecs_cluster" "main" {
  name = "${var.name}-cluster"

  setting {
    name  = "containerInsights"
    value = "enabled"
  }
}

resource "aws_service_discovery_private_dns_namespace" "main" {
  name        = "${var.name}.internal"
  description = "Private DNS for service-to-service calls"
  vpc         = aws_vpc.main.id
}

resource "aws_service_discovery_service" "service" {
  for_each = local.services

  name = each.key

  dns_config {
    namespace_id   = aws_service_discovery_private_dns_namespace.main.id
    routing_policy = "MULTIVALUE"

    dns_records {
      ttl  = 10
      type = "A"
    }
  }

  health_check_custom_config {
    failure_threshold = 1
  }
}

resource "aws_cloudwatch_log_group" "service" {
  for_each = local.services

  name              = "/ecs/${var.name}/${each.key}"
  retention_in_days = 30
}

resource "aws_ecs_task_definition" "service" {
  for_each = local.services

  family                   = "${var.name}-${each.key}"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = each.value.cpu
  memory                   = each.value.memory
  execution_role_arn       = aws_iam_role.task_execution.arn
  task_role_arn            = aws_iam_role.task[each.key].arn

  container_definitions = jsonencode([{
    name         = each.key
    image        = "${aws_ecr_repository.service[each.key].repository_url}:${var.image_tag}"
    essential    = true
    portMappings = [{ containerPort = each.value.port, protocol = "tcp" }]
    environment  = [for k, v in each.value.env : { name = k, value = v }]
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        "awslogs-group"         = aws_cloudwatch_log_group.service[each.key].name
        "awslogs-region"        = var.aws_region
        "awslogs-stream-prefix" = each.key
      }
    }
  }])
}

resource "aws_ecs_service" "service" {
  for_each = local.services

  name            = each.key
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.service[each.key].arn
  desired_count   = var.service_desired_count
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = aws_subnet.public[*].id
    security_groups  = [aws_security_group.ecs.id]
    assign_public_ip = true
  }

  service_registries {
    registry_arn = aws_service_discovery_service.service[each.key].arn
  }

  dynamic "load_balancer" {
    for_each = each.key == "claim-service" ? [1] : []
    content {
      target_group_arn = aws_lb_target_group.claim.arn
      container_name   = each.key
      container_port   = each.value.port
    }
  }

  depends_on = [aws_lb_listener.http]
}

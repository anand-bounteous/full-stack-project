# One database per service, matching docker-compose:
#   claims   -> MySQL      (claim-service, Camunda 7 engine)
#   payments -> MySQL      (payment-service)
#   policies -> PostgreSQL (policy-service, Camunda 7 engine)

locals {
  databases = {
    claims = {
      engine         = "mysql"
      engine_version = "8.0"
      parameter      = "mysql8.0"
    }
    payments = {
      engine         = "mysql"
      engine_version = "8.0"
      parameter      = "mysql8.0"
    }
    policies = {
      engine         = "postgres"
      engine_version = "16"
      parameter      = "postgres16"
    }
  }
}

resource "aws_db_subnet_group" "main" {
  name       = "${var.name}-db"
  subnet_ids = aws_subnet.private[*].id

  tags = { Name = "${var.name}-db" }
}

# Camunda 7 requires READ COMMITTED on MySQL (ENGINE-12019).
resource "aws_db_parameter_group" "mysql" {
  name   = "${var.name}-mysql8-rc"
  family = "mysql8.0"

  parameter {
    name         = "transaction_isolation"
    value        = "READ-COMMITTED"
    apply_method = "pending-reboot"
  }
}

resource "aws_db_instance" "service" {
  for_each = local.databases

  identifier              = "${var.name}-${each.key}"
  engine                  = each.value.engine
  engine_version          = each.value.engine_version
  instance_class          = var.db_instance_class
  allocated_storage       = 20
  max_allocated_storage   = 100
  storage_encrypted       = true
  db_name                 = each.key
  username                = each.key
  password                = var.db_password
  db_subnet_group_name    = aws_db_subnet_group.main.name
  parameter_group_name    = each.value.engine == "mysql" ? aws_db_parameter_group.mysql.name : null
  vpc_security_group_ids  = [aws_security_group.db.id]
  publicly_accessible     = false
  multi_az                = false
  backup_retention_period = 7
  skip_final_snapshot     = var.environment != "prod"
  deletion_protection     = var.environment == "prod"

  tags = { Name = "${var.name}-${each.key}", database = each.key }
}

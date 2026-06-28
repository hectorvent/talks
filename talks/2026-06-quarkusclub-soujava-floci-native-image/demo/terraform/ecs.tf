locals {
  # Use the explicit image_url once the image is pushed; otherwise the repo:tag.
  app_image = var.image_url != "" ? var.image_url : "${aws_ecr_repository.app.repository_url}:${var.image_tag}"
}

resource "aws_ecs_cluster" "demo" {
  name = var.ecs_cluster
}

# Bridge networking + EC2 compatibility keeps us off Fargate/awsvpc (no VPC/subnets
# to wire up) and lets the container publish a host port for the tunnel.
resource "aws_ecs_task_definition" "app" {
  family                   = var.ecs_service
  requires_compatibilities = ["EC2"]
  network_mode             = "bridge"
  execution_role_arn       = aws_iam_role.ecs_task_execution.arn
  task_role_arn            = aws_iam_role.ecs_task.arn

  container_definitions = jsonencode([
    {
      name      = var.ecs_service
      image     = local.app_image
      essential = true
      memory    = 512
      portMappings = [
        {
          containerPort = var.app_port
          hostPort      = var.app_port
          protocol      = "tcp"
        }
      ]
      environment = [
        { name = "AWS_ENDPOINT_URL", value = var.container_endpoint },
        { name = "AWS_REGION", value = var.region },
        { name = "AWS_ACCESS_KEY_ID", value = "test" },
        { name = "AWS_SECRET_ACCESS_KEY", value = "test" },
        { name = "TX_QUEUE", value = var.queue_name },
        { name = "TX_TABLE", value = var.table_name },
        { name = "RECEIPTS_BUCKET", value = var.bucket_name }
      ]
      logConfiguration = {
        logDriver = "awslogs"
        options = {
          "awslogs-group"         = aws_cloudwatch_log_group.app.name
          "awslogs-region"        = var.region
          "awslogs-stream-prefix" = "app"
        }
      }
    }
  ])
}

resource "aws_ecs_service" "app" {
  name            = var.ecs_service
  cluster         = aws_ecs_cluster.demo.id
  task_definition = aws_ecs_task_definition.app.arn
  desired_count   = 1
  launch_type     = "EC2"
}

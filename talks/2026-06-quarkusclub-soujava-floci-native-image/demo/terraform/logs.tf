resource "aws_cloudwatch_log_group" "lambda" {
  name              = "/aws/lambda/${var.lambda_name}"
  retention_in_days = 1
}

resource "aws_cloudwatch_log_group" "app" {
  name              = "/ecs/${var.ecs_service}"
  retention_in_days = 1
}

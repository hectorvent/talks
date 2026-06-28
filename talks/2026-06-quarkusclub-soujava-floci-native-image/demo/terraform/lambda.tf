# Built by 10-build-lambda.sh before `terraform apply`.
locals {
  lambda_zip = "${path.module}/../build/fraud-lambda.zip"
}

resource "aws_lambda_function" "fraud" {
  function_name    = var.lambda_name
  runtime          = "python3.12"
  handler          = "handler.handler"
  role             = aws_iam_role.lambda_exec.arn
  filename         = local.lambda_zip
  source_code_hash = fileexists(local.lambda_zip) ? filebase64sha256(local.lambda_zip) : null
  timeout          = 30
  memory_size      = 256

  environment {
    variables = {
      AWS_ENDPOINT_URL  = var.container_endpoint
      TX_TABLE          = var.table_name
      RECEIPTS_BUCKET   = var.bucket_name
      BLOCKLIST         = var.blocklist
      HIGH_AMOUNT       = var.high_amount
      VELOCITY_MAX      = var.velocity_max
      VELOCITY_WINDOW_S = var.velocity_window_s
      SPEED_KMH         = var.speed_kmh
    }
  }

  depends_on = [aws_cloudwatch_log_group.lambda]
}

# Real SQS -> Lambda trigger (this is what the old demo only simulated).
resource "aws_lambda_event_source_mapping" "sqs_to_fraud" {
  event_source_arn = aws_sqs_queue.transactions.arn
  function_name    = aws_lambda_function.fraud.arn
  batch_size       = 1
  enabled          = true
}

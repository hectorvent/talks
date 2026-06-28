output "queue_url" {
  value = aws_sqs_queue.transactions.url
}

output "table_name" {
  value = aws_dynamodb_table.transactions.name
}

output "bucket_name" {
  value = aws_s3_bucket.receipts.bucket
}

output "ecr_repository_url" {
  value = aws_ecr_repository.app.repository_url
}

output "lambda_name" {
  value = aws_lambda_function.fraud.function_name
}

output "app_url" {
  value = "http://localhost:${var.app_port}"
}

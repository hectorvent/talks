# Transaction submissions land here; the Lambda is event-source-mapped to it.
resource "aws_sqs_queue" "transactions" {
  name                       = var.queue_name
  visibility_timeout_seconds = 30
  message_retention_seconds  = 3600
}

# Scored transactions — board system of record + per-user history.
# HASH user_id + RANGE sort_key ("<ts>#<tx_id>") makes per-user Query chronological.
resource "aws_dynamodb_table" "transactions" {
  name         = var.table_name
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "user_id"
  range_key    = "sort_key"

  attribute {
    name = "user_id"
    type = "S"
  }
  attribute {
    name = "sort_key"
    type = "S"
  }
}

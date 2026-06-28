# Raw transaction receipts written by the Lambda.
resource "aws_s3_bucket" "receipts" {
  bucket = var.bucket_name
}

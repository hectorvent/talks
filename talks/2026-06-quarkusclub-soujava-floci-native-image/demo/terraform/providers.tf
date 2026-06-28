terraform {
  required_version = ">= 1.5"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

# All AWS calls are redirected to Floci. Terraform runs on the host, so it uses
# the localhost endpoint; the skip_* flags stop the provider from trying to reach
# real AWS metadata/STS for credential validation.
provider "aws" {
  region                      = var.region
  access_key                  = "test"
  secret_key                  = "test"
  s3_use_path_style           = true
  skip_credentials_validation = true
  skip_metadata_api_check     = true
  skip_requesting_account_id  = true

  endpoints {
    s3       = var.floci_endpoint
    sqs      = var.floci_endpoint
    dynamodb = var.floci_endpoint
    lambda   = var.floci_endpoint
    iam      = var.floci_endpoint
    sts      = var.floci_endpoint
    ecr      = var.floci_endpoint
    ecs      = var.floci_endpoint
    logs     = var.floci_endpoint
  }
}

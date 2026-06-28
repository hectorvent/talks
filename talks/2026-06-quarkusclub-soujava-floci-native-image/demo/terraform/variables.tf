variable "region" {
  type    = string
  default = "us-east-1"
}

# Endpoint Terraform (on the host) uses to reach Floci.
variable "floci_endpoint" {
  type    = string
  default = "http://localhost:4566"
}

# Endpoint that code running INSIDE a Floci-spawned container (Lambda, ECS task)
# must use to reach Floci back on the host.
variable "container_endpoint" {
  type    = string
  default = "http://host.docker.internal:4566"
}

variable "queue_name" {
  type    = string
  default = "transactions"
}

variable "table_name" {
  type    = string
  default = "transactions"
}

variable "bucket_name" {
  type    = string
  default = "fraud-receipts"
}

variable "lambda_name" {
  type    = string
  default = "FraudCheck"
}

variable "ecr_repo" {
  type    = string
  default = "fraud-app"
}

variable "ecs_cluster" {
  type    = string
  default = "fraud-demo"
}

variable "ecs_service" {
  type    = string
  default = "fraud-app"
}

variable "app_port" {
  type    = number
  default = 8080
}

variable "image_tag" {
  type    = string
  default = "latest"
}

# Full image reference to run in ECS. Left empty until the image is pushed; the
# orchestrator passes it on the second (full) apply. Falls back to the ECR repo
# URL + tag when empty.
variable "image_url" {
  type    = string
  default = ""
}

# Fraud-rule knobs, injected into the Lambda env (presenter-tunable).
variable "blocklist" {
  type    = string
  default = "Pyongyang,Tehran"
}

variable "high_amount" {
  type    = string
  default = "5000"
}

variable "velocity_max" {
  type    = string
  default = "5"
}

variable "velocity_window_s" {
  type    = string
  default = "60"
}

variable "speed_kmh" {
  type    = string
  default = "900"
}

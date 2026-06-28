# OCI registry (registry:2) the Quarkus image is pushed to before ECS runs it.
resource "aws_ecr_repository" "app" {
  name                 = var.ecr_repo
  image_tag_mutability = "MUTABLE"
  force_delete         = true
}

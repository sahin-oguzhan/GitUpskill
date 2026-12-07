variable "project_name" {
  description = "Project identifier used in resource naming and tags."
  type        = string
  default     = "gitupskill"
}

variable "environment" {
  description = "Target deployment environment (dev, staging, prod)."
  type        = string
  default     = "dev"

  validation {
    condition     = contains(["dev", "staging", "prod"], var.environment)
    error_message = "environment must be one of: dev, staging, prod."
  }
}

variable "aws_region" {
  description = "AWS region for S3 object storage."
  type        = string
  default     = "eu-central-1"
}

variable "cors_allowed_origins" {
  description = "Explicit list of frontend origins allowed for presigned S3 PUT/GET requests."
  type        = list(string)
  default     = ["http://localhost:3000"]
}

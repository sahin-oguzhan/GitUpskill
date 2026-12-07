output "s3_bucket_name" {
  description = "Provisioned S3 bucket name for GitUpskill assets."
  value       = aws_s3_bucket.assets.bucket
}

output "s3_bucket_arn" {
  description = "ARN of the GitUpskill S3 assets bucket."
  value       = aws_s3_bucket.assets.arn
}

output "backend_s3_policy_arn" {
  description = "ARN of the least-privilege IAM policy for backend S3 operations."
  value       = aws_iam_policy.backend_s3.arn
}

output "backend_s3_role_arn" {
  description = "ARN of the backend service IAM role."
  value       = aws_iam_role.backend_s3_role.arn
}

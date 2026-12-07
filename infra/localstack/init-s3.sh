#!/usr/bin/env bash
set -euo pipefail

BUCKET_NAME="${AWS_S3_BUCKET:-gitupskill-assets}"
REGION="${AWS_REGION:-eu-central-1}"

echo "[localstack-init] Ensuring S3 bucket '${BUCKET_NAME}' exists in '${REGION}'..."
awslocal s3api head-bucket --bucket "${BUCKET_NAME}" 2>/dev/null || \
  awslocal s3api create-bucket \
    --bucket "${BUCKET_NAME}" \
    --region "${REGION}" \
    --create-bucket-configuration LocationConstraint="${REGION}"

awslocal s3api put-bucket-cors \
  --bucket "${BUCKET_NAME}" \
  --cors-configuration '{
    "CORSRules": [
      {
        "AllowedHeaders": ["*"],
        "AllowedMethods": ["GET", "PUT", "HEAD"],
        "AllowedOrigins": ["http://localhost:3000"],
        "ExposeHeaders": ["ETag"],
        "MaxAgeSeconds": 3000
      }
    ]
  }'

echo "[localstack-init] S3 bucket '${BUCKET_NAME}' ready."

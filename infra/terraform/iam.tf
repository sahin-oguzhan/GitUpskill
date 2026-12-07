data "aws_iam_policy_document" "backend_s3_access" {
  statement {
    sid       = "AllowBucketListing"
    effect    = "Allow"
    actions   = ["s3:ListBucket"]
    resources = [aws_s3_bucket.assets.arn]
  }

  statement {
    sid    = "AllowScopedObjectOperations"
    effect = "Allow"
    actions = [
      "s3:GetObject",
      "s3:PutObject",
      "s3:DeleteObject"
    ]
    resources = ["${aws_s3_bucket.assets.arn}/*"]
  }
}

resource "aws_iam_policy" "backend_s3" {
  name        = "${var.project_name}-backend-s3-${var.environment}"
  description = "Least-privilege S3 access policy for GitUpskill backend service."
  policy      = data.aws_iam_policy_document.backend_s3_access.json
}

data "aws_iam_policy_document" "backend_assume_role" {
  statement {
    sid     = "AllowEC2OrComputeAssumeRole"
    effect  = "Allow"
    actions = ["sts:AssumeRole"]

    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com", "ec2.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "backend_s3_role" {
  name               = "${var.project_name}-backend-s3-role-${var.environment}"
  assume_role_policy = data.aws_iam_policy_document.backend_assume_role.json
}

resource "aws_iam_role_policy_attachment" "backend_s3" {
  role       = aws_iam_role.backend_s3_role.name
  policy_arn = aws_iam_policy.backend_s3.arn
}

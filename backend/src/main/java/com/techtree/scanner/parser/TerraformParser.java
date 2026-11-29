package com.techtree.scanner.parser;

import com.techtree.domain.ArtifactType;
import com.techtree.domain.DetectedSkillSignal;
import com.techtree.scanner.ArtifactFile;
import com.techtree.scanner.ArtifactParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Parses Terraform (*.tf) IaC files for Terraform mastery, AWS cloud resources, and security hardening.
 */
@Component
public class TerraformParser implements ArtifactParser {

    private static final Pattern TF_BLOCK = Pattern.compile(
            "(?m)^\\s*(terraform|provider|resource|data|module|variable|output)\\b");

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.TERRAFORM;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.endsWith(".tf") && !lower.contains(".terraform/");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String content = file.content();
        if (!TF_BLOCK.matcher(content).find()) {
            return List.of();
        }

        String lower = content.toLowerCase(Locale.ROOT);
        List<DetectedSkillSignal> signals = new ArrayList<>();

        int tfBonus = 0;
        List<String> tfHighlights = new ArrayList<>();
        if (lower.contains("required_version") || lower.contains("required_providers")) {
            tfBonus += 35;
            tfHighlights.add("pinned provider versions");
        }
        if (lower.contains("validation {")) {
            tfBonus += 25;
            tfHighlights.add("variable validation");
        }
        if (lower.contains("module \"")) {
            tfBonus += 40;
            tfHighlights.add("reusable modules");
        }

        signals.add(new DetectedSkillSignal(
                "terraform",
                file.repositoryName(),
                file.filePath(),
                ArtifactType.TERRAFORM,
                260,
                tfBonus,
                tfHighlights.isEmpty() ? "Terraform IaC configuration" : "Terraform IaC (" + String.join(", ", tfHighlights) + ")"));

        if (lower.contains("provider \"aws\"") || lower.contains("\"aws_")) {
            int awsBonus = 0;
            List<String> awsHighlights = new ArrayList<>();
            if (lower.contains("aws_s3_bucket_public_access_block")) {
                awsBonus += 45;
                awsHighlights.add("S3 Public Access Block");
            }
            if (lower.contains("aws_s3_bucket_server_side_encryption_configuration")) {
                awsBonus += 35;
                awsHighlights.add("S3 SSE encryption");
            }
            if (lower.contains("aws_iam_policy") || lower.contains("aws_iam_role")) {
                awsBonus += 45;
                awsHighlights.add("least-privilege IAM");
            }
            if (lower.contains("aws:securetransport")) {
                awsBonus += 30;
                awsHighlights.add("TLS-only bucket policy");
            }

            signals.add(new DetectedSkillSignal(
                    "aws-cloud",
                    file.repositoryName(),
                    file.filePath(),
                    ArtifactType.TERRAFORM,
                    270,
                    awsBonus,
                    awsHighlights.isEmpty() ? "AWS Terraform resources" : "Hardened AWS Terraform (" + String.join(", ", awsHighlights) + ")"));
        }

        if (lower.contains("aws_eks_") || lower.contains("provider \"kubernetes\"") || lower.contains("\"kubernetes_")) {
            signals.add(new DetectedSkillSignal(
                    "kubernetes",
                    file.repositoryName(),
                    file.filePath(),
                    ArtifactType.TERRAFORM,
                    240,
                    40,
                    "Kubernetes / EKS provisioned via Terraform"));
        }

        if (lower.contains("aws_db_instance") && lower.contains("postgres")) {
            signals.add(new DetectedSkillSignal(
                    "postgresql",
                    file.repositoryName(),
                    file.filePath(),
                    ArtifactType.TERRAFORM,
                    210,
                    35,
                    "Managed PostgreSQL RDS provisioned via Terraform"));
        }

        return signals;
    }
}

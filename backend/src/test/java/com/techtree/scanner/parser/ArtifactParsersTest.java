package com.techtree.scanner.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.techtree.domain.DetectedSkillSignal;
import com.techtree.scanner.ArtifactFile;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ArtifactParsersTest {

    @Test
    void pomXmlParserDetectsFullSpringStackAndRejectsXxe() {
        PomXmlParser parser = new PomXmlParser();
        assertThat(parser.supportsPath("backend/pom.xml")).isTrue();
        assertThat(parser.supportsPath("pom.xml")).isTrue();
        assertThat(parser.supportsPath("pom.yml")).isFalse();

        String pom = """
                <?xml version="1.0" encoding="UTF-8"?>
                <project>
                  <properties><java.version>21</java.version></properties>
                  <dependencies>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-actuator</artifactId></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
                    <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-mongodb</artifactId></dependency>
                    <dependency><groupId>org.springframework.kafka</groupId><artifactId>spring-kafka</artifactId></dependency>
                    <dependency><groupId>software.amazon.awssdk</groupId><artifactId>s3</artifactId></dependency>
                    <dependency><groupId>org.testcontainers</groupId><artifactId>junit-jupiter</artifactId></dependency>
                  </dependencies>
                </project>
                """;

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("techtree", "backend/pom.xml", pom));
        Set<String> skillIds = signals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet());

        assertThat(skillIds).containsExactlyInAnyOrder(
                "java-core", "spring-boot", "spring-security", "postgresql",
                "mongodb", "apache-kafka", "aws-cloud", "automated-testing");

        // XXE payload MUST be rejected safely without throwing
        String xxePom = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
                <project><name>&xxe;</name></project>
                """;
        assertThat(parser.parse(new ArtifactFile("evil", "pom.xml", xxePom))).isEmpty();
    }

    @Test
    void packageJsonParserDetectsFrontendAndNodeStackAndSkipsNodeModules() {
        PackageJsonParser parser = new PackageJsonParser(new ObjectMapper());
        assertThat(parser.supportsPath("frontend/package.json")).isTrue();
        assertThat(parser.supportsPath("node_modules/react/package.json")).isFalse();

        String pkg = """
                {
                  "dependencies": {
                    "next": "15.5.0",
                    "react": "19.0.0",
                    "tailwindcss": "3.4.17",
                    "lucide-react": "0.487.0",
                    "express": "4.21.0",
                    "@aws-sdk/client-s3": "3.700.0"
                  },
                  "devDependencies": {
                    "typescript": "5.8.0",
                    "@playwright/test": "1.50.0"
                  }
                }
                """;

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("web", "frontend/package.json", pkg));
        Set<String> skillIds = signals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet());

        assertThat(skillIds).containsExactlyInAnyOrder(
                "typescript", "react", "nextjs", "tailwind-css",
                "nodejs-backend", "aws-cloud", "automated-testing");

        assertThat(parser.parse(new ArtifactFile("broken", "package.json", "{not-json"))).isEmpty();
    }

    @Test
    void dockerfileParserRewardsMultiStageAndNonRootHardening() {
        DockerfileParser parser = new DockerfileParser();
        assertThat(parser.supportsPath("backend/Dockerfile")).isTrue();
        assertThat(parser.supportsPath("Dockerfile.prod")).isTrue();
        assertThat(parser.supportsPath("docker-compose.yml")).isFalse();

        String dockerfile = """
                FROM eclipse-temurin:21-jdk-alpine AS builder
                WORKDIR /app
                FROM eclipse-temurin:21-jre-alpine AS runtime
                USER techtree
                HEALTHCHECK CMD wget -qO- http://localhost:8080/actuator/health || exit 1
                ENTRYPOINT ["java", "-jar", "app.jar"]
                """;

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("techtree", "backend/Dockerfile", dockerfile));
        assertThat(signals).hasSize(1);
        assertThat(signals.getFirst().skillId()).isEqualTo("docker");
        assertThat(signals.getFirst().bonusPoints()).isGreaterThanOrEqualTo(120);
        assertThat(signals.getFirst().evidenceSummary())
                .contains("multi-stage build")
                .contains("non-root USER")
                .contains("HEALTHCHECK");
    }

    @Test
    void kubernetesManifestParserDetectsHpaProbesAndSecurityContext() {
        KubernetesManifestParser parser = new KubernetesManifestParser();
        assertThat(parser.supportsPath("infra/k8s/backend-deployment.yaml")).isTrue();
        assertThat(parser.supportsPath(".github/workflows/deploy.yml")).isFalse();

        String manifest = """
                apiVersion: apps/v1
                kind: Deployment
                spec:
                  template:
                    spec:
                      securityContext:
                        runAsNonRoot: true
                      containers:
                        - name: backend
                          resources:
                            requests: { cpu: "250m" }
                            limits: { cpu: "1000m" }
                          readinessProbe:
                            httpGet: { path: /actuator/health/readiness, port: 8080 }
                ---
                apiVersion: autoscaling/v2
                kind: HorizontalPodAutoscaler
                """;

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("techtree", "infra/k8s/stack.yaml", manifest));
        assertThat(signals).hasSize(1);
        assertThat(signals.getFirst().skillId()).isEqualTo("kubernetes");
        assertThat(signals.getFirst().bonusPoints()).isGreaterThanOrEqualTo(150);
    }

    @Test
    void githubWorkflowParserDetectsCiTestsDockerAndTerraform() {
        GitHubWorkflowParser parser = new GitHubWorkflowParser();
        assertThat(parser.supportsPath(".github/workflows/ci.yml")).isTrue();
        assertThat(parser.supportsPath("infra/k8s/ci.yml")).isFalse();

        String workflow = """
                name: CI
                on: [push]
                permissions:
                  contents: read
                jobs:
                  verify:
                    strategy:
                      matrix:
                        java: [21]
                    steps:
                      - run: ./mvnw clean test
                      - uses: docker/build-push-action@v6
                      - uses: hashicorp/setup-terraform@v3
                """;

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("techtree", ".github/workflows/ci.yml", workflow));
        Set<String> skillIds = signals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet());

        assertThat(skillIds).containsExactlyInAnyOrder(
                "github-actions", "automated-testing", "docker", "terraform");
    }

    @Test
    void terraformParserDetectsIacAndHardenedAwsResources() {
        TerraformParser parser = new TerraformParser();
        assertThat(parser.supportsPath("infra/terraform/s3.tf")).isTrue();
        assertThat(parser.supportsPath(".terraform/modules/s3.tf")).isFalse();

        String tf = """
                terraform {
                  required_version = ">= 1.6.0"
                }
                provider "aws" {
                  region = "eu-central-1"
                }
                resource "aws_s3_bucket_public_access_block" "assets" {
                  block_public_acls = true
                }
                resource "aws_s3_bucket_server_side_encryption_configuration" "assets" {}
                resource "aws_iam_policy" "backend_s3" {}
                # Enforce aws:SecureTransport = false deny
                """;

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("techtree", "infra/terraform/s3.tf", tf));
        Set<String> skillIds = signals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet());

        assertThat(skillIds).containsExactlyInAnyOrder("terraform", "aws-cloud");
        DetectedSkillSignal awsSignal = signals.stream().filter(s -> s.skillId().equals("aws-cloud")).findFirst().orElseThrow();
        assertThat(awsSignal.bonusPoints()).isGreaterThanOrEqualTo(120);
    }
}

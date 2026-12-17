package com.gitupskill.scanner.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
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

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("gitupskill", "backend/pom.xml", pom));
        Set<String> skillIds = signals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet());

        assertThat(skillIds).containsExactlyInAnyOrder(
                "java-core", "spring-boot", "api-security", "postgresql",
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
                USER gitupskill
                HEALTHCHECK CMD wget -qO- http://localhost:8080/actuator/health || exit 1
                ENTRYPOINT ["java", "-jar", "app.jar"]
                """;

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("gitupskill", "backend/Dockerfile", dockerfile));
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

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("gitupskill", "infra/k8s/stack.yaml", manifest));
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

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("gitupskill", ".github/workflows/ci.yml", workflow));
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

        List<DetectedSkillSignal> signals = parser.parse(new ArtifactFile("gitupskill", "infra/terraform/s3.tf", tf));
        Set<String> skillIds = signals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet());

        assertThat(skillIds).containsExactlyInAnyOrder("terraform", "aws-cloud");
        DetectedSkillSignal awsSignal = signals.stream().filter(s -> s.skillId().equals("aws-cloud")).findFirst().orElseThrow();
        assertThat(awsSignal.bonusPoints()).isGreaterThanOrEqualTo(120);
    }

    @Test
    void multiDomainParsersDetectGradlePythonGoDotNetRustFlutterAndGitLabCi() {
        // Gradle (Kotlin + Spring Boot + GraphQL + GCP)
        GradleBuildParser gradleParser = new GradleBuildParser();
        assertThat(gradleParser.supportsPath("service/build.gradle.kts")).isTrue();
        List<DetectedSkillSignal> gradleSignals = gradleParser.parse(new ArtifactFile("jvm", "build.gradle.kts", """
                plugins { kotlin("jvm") version "2.0.0"; id("org.springframework.boot") version "3.3.0" }
                kotlin { jvmToolchain(21) }
                dependencies {
                  implementation("org.springframework.boot:spring-boot-starter-graphql")
                  implementation("com.google.cloud:google-cloud-storage")
                  testImplementation("org.testcontainers:junit-jupiter")
                }
                """));
        assertThat(gradleSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("java-core", "spring-boot", "graphql-grpc", "gcp-azure-cloud", "automated-testing");

        // Python (FastAPI + SQLAlchemy + Qdrant + Pytest)
        PythonManifestParser pyParser = new PythonManifestParser();
        assertThat(pyParser.supportsPath("api/pyproject.toml")).isTrue();
        List<DetectedSkillSignal> pySignals = pyParser.parse(new ArtifactFile("py-api", "pyproject.toml", """
                [project]
                dependencies = ["fastapi", "uvicorn", "sqlalchemy", "alembic", "qdrant-client", "pyjwt", "pytest"]
                """));
        assertThat(pySignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("python-core", "python-web", "postgresql", "search-vector-db", "api-security", "automated-testing");

        // Go (Gin + gRPC + pgx + NATS)
        GoModParser goParser = new GoModParser();
        assertThat(goParser.supportsPath("go.mod")).isTrue();
        List<DetectedSkillSignal> goSignals = goParser.parse(new ArtifactFile("go-svc", "go.mod", """
                module github.com/demo/order-svc
                require (
                  github.com/gin-gonic/gin v1.10.0
                  google.golang.org/grpc v1.65.0
                  github.com/jackc/pgx/v5 v5.6.0
                  github.com/nats-io/nats.go v1.36.0
                )
                """));
        assertThat(goSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("go-backend", "graphql-grpc", "postgresql", "apache-kafka");

        // .NET (*.csproj + EF Core + JWT + xUnit + XXE rejection)
        DotNetCsprojParser dotnetParser = new DotNetCsprojParser();
        assertThat(dotnetParser.supportsPath("src/Api/Api.csproj")).isTrue();
        List<DetectedSkillSignal> dotnetSignals = dotnetParser.parse(new ArtifactFile("net-api", "Api.csproj", """
                <Project Sdk="Microsoft.NET.Sdk.Web">
                  <PropertyGroup><TargetFramework>net9.0</TargetFramework></PropertyGroup>
                  <ItemGroup>
                    <PackageReference Include="Npgsql.EntityFrameworkCore.PostgreSQL" Version="9.0.0" />
                    <PackageReference Include="Microsoft.AspNetCore.Authentication.JwtBearer" Version="9.0.0" />
                    <PackageReference Include="xunit" Version="2.9.0" />
                  </ItemGroup>
                </Project>
                """));
        assertThat(dotnetSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("dotnet-backend", "postgresql", "api-security", "automated-testing");
        assertThat(dotnetParser.parse(new ArtifactFile("evil", "Evil.csproj",
                "<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]><Project>&xxe;</Project>"))).isEmpty();

        // Rust (Axum + Tokio + sqlx + tonic)
        RustCargoParser rustParser = new RustCargoParser();
        assertThat(rustParser.supportsPath("Cargo.toml")).isTrue();
        List<DetectedSkillSignal> rustSignals = rustParser.parse(new ArtifactFile("rust-svc", "Cargo.toml", """
                [package]
                name = "edge-gateway"
                [dependencies]
                tokio = "1"
                axum = "0.7"
                tonic = "0.12"
                sqlx = "0.8"
                """));
        assertThat(rustSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("rust-systems", "graphql-grpc", "postgresql");

        // Flutter (pubspec.yaml + Riverpod + flutter_test)
        FlutterPubspecParser flutterParser = new FlutterPubspecParser();
        assertThat(flutterParser.supportsPath("mobile/pubspec.yaml")).isTrue();
        List<DetectedSkillSignal> flutterSignals = flutterParser.parse(new ArtifactFile("app", "pubspec.yaml", """
                name: gitupskill_mobile
                dependencies:
                  flutter:
                    sdk: flutter
                  flutter_riverpod: ^2.5.1
                dev_dependencies:
                  flutter_test:
                    sdk: flutter
                """));
        assertThat(flutterSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("mobile-cross", "state-data-layer", "automated-testing");

        // GitLab CI (.gitlab-ci.yml)
        GitLabCiParser gitlabParser = new GitLabCiParser();
        assertThat(gitlabParser.supportsPath(".gitlab-ci.yml")).isTrue();
        List<DetectedSkillSignal> gitlabSignals = gitlabParser.parse(new ArtifactFile("repo", ".gitlab-ci.yml", """
                stages: [test, build]
                test_job:
                  script:
                    - pytest
                    - docker build .
                """));
        assertThat(gitlabSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("github-actions", "automated-testing", "docker");

        // Expanded PackageJsonParser (Vue/Nuxt + State + Security + GraphQL)
        PackageJsonParser pkgParser = new PackageJsonParser(new ObjectMapper());
        List<DetectedSkillSignal> frontSignals = pkgParser.parse(new ArtifactFile("multi-fe", "package.json", """
                {
                  "dependencies": {
                    "nuxt": "3.14.0",
                    "pinia": "2.2.0",
                    "@trpc/server": "11.0.0",
                    "helmet": "8.0.0",
                    "react-native": "0.76.0"
                  }
                }
                """));
        assertThat(frontSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("typescript", "vue-nuxt", "state-data-layer", "graphql-grpc", "api-security", "mobile-cross");

        // Pure Vanilla JS (Vite + ESM, no typescript dependency) still unlocks JavaScript / TypeScript root
        List<DetectedSkillSignal> vanillaJsSignals = pkgParser.parse(new ArtifactFile("js-vite", "package.json", """
                {
                  "type": "module",
                  "dependencies": { "react": "19.0.0" },
                  "devDependencies": { "vite": "6.0.0", "eslint": "9.0.0" }
                }
                """));
        assertThat(vanillaJsSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .containsExactlyInAnyOrder("typescript", "react");
    }

    @Test
    void detectsAiMlEmbeddedAndSystemsStacks() {
        // Python AI/ML + LLM + MLOps
        PythonManifestParser pyParser = new PythonManifestParser();
        List<DetectedSkillSignal> pyMl = pyParser.parse(new ArtifactFile("ml-lab", "pyproject.toml", """
                [project]
                dependencies = ["torch", "transformers", "langchain", "mlflow", "onnxruntime", "pytest"]
                """));
        assertThat(pyMl.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("ai-ml-core", "llm-genai", "mlops-serving");

        // JS/TS GenAI & ML runtime
        PackageJsonParser pkgParser = new PackageJsonParser(new ObjectMapper());
        List<DetectedSkillSignal> jsMl = pkgParser.parse(new ArtifactFile("ai-web", "package.json", """
                {
                  "dependencies": {
                    "@tensorflow/tfjs": "4.22.0",
                    "@langchain/openai": "0.3.0",
                    "onnxruntime-web": "1.20.0"
                  }
                }
                """));
        assertThat(jsMl.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("ai-ml-core", "llm-genai", "mlops-serving");

        // Embedded Rust & Rust ML
        RustCargoParser rustParser = new RustCargoParser();
        List<DetectedSkillSignal> rustEmbedded = rustParser.parse(new ArtifactFile("fw", "Cargo.toml", """
                [package]
                name = "blinky"
                [dependencies]
                embedded-hal = "1.0"
                cortex-m = "0.7"
                embassy-executor = "0.6"
                candle-core = "0.8"
                tokenizers = "0.20"
                """));
        assertThat(rustEmbedded.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("embedded-rust", "ai-ml-core", "llm-genai");

        // Embedded C/C++ + RTOS manifests
        EmbeddedManifestParser embeddedParser = new EmbeddedManifestParser();
        assertThat(embeddedParser.supportsPath("firmware/platformio.ini")).isTrue();
        assertThat(embeddedParser.supportsPath("firmware/src/main.cpp")).isFalse();
        List<DetectedSkillSignal> pioSignals = embeddedParser.parse(new ArtifactFile("fw", "platformio.ini", """
                [env:esp32dev]
                platform = espressif32
                board = esp32dev
                framework = espidf
                lib_deps = freertos
                """));
        assertThat(pioSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("embedded-c", "embedded-rtos");

        List<DetectedSkillSignal> zephyrSignals = embeddedParser.parse(new ArtifactFile("zephyr-app", "prj.conf", """
                CONFIG_GPIO=y
                CONFIG_FREERTOS_HZ=1000
                """));
        assertThat(zephyrSignals.stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("embedded-c", "embedded-rtos");

        // Systems: Zig, native CMake, Linux kernel/eBPF, embedded CMake
        SystemsBuildParser systemsParser = new SystemsBuildParser();
        assertThat(systemsParser.supportsPath("build.zig")).isTrue();
        assertThat(systemsParser.supportsPath("node_modules/pkg/CMakeLists.txt")).isFalse();
        assertThat(systemsParser.parse(new ArtifactFile("zig-tool", "build.zig", """
                const std = @import("std");
                pub fn build(b: *std.Build) void {
                    _ = b.addExecutable(.{ .name = "tool", .root_module = undefined });
                }
                """))
                .stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("zig-asm-wasm");

        assertThat(systemsParser.parse(new ArtifactFile("native", "CMakeLists.txt", """
                cmake_minimum_required(VERSION 3.24)
                project(native_worker CXX)
                add_executable(worker src/main.cpp)
                target_compile_options(worker PRIVATE -Wall -Wextra -fsanitize=address)
                """))
                .stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("c-cpp-systems");

        assertThat(systemsParser.parse(new ArtifactFile("kmod", "Makefile", """
                obj-m += tracer.o
                KDIR := /lib/modules/$(shell uname -r)/build
                """)).stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("linux-kernel-ebpf");

        assertThat(systemsParser.parse(new ArtifactFile("stm32-fw", "CMakeLists.txt", """
                cmake_minimum_required(VERSION 3.20)
                project(stm32_fw C)
                set(CMAKE_C_COMPILER arm-none-eabi-gcc)
                add_subdirectory(freertos)
                """))
                .stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("embedded-c", "embedded-rtos");

        // Robotics (ROS 2 + OpenCV + MuJoCo)
        assertThat(systemsParser.parse(new ArtifactFile("ros2-nav", "CMakeLists.txt", """
                cmake_minimum_required(VERSION 3.20)
                project(nav_node)
                find_package(ament_cmake REQUIRED)
                find_package(rclcpp REQUIRED)
                find_package(OpenCV REQUIRED)
                """))
                .stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("c-cpp-systems", "embedded-rtos");

        assertThat(pyParser.parse(new ArtifactFile("sim-bot", "requirements.txt", """
                rclpy==3.3.0
                opencv-python==4.10.0
                mujoco==3.2.0
                """))
                .stream().map(DetectedSkillSignal::skillId).collect(Collectors.toSet()))
                .contains("python-core", "ai-ml-core", "embedded-rtos");
    }
}

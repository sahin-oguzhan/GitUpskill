package com.gitupskill.domain;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generates actionable technical Boss Quests for locked and frontier (AVAILABLE) Skill Tree nodes
 * across all 31 multi-domain core engineering nodes with active-stack smart prioritization.
 */
@Service
public class BossQuestGenerator {

    private static final Set<SkillCategory> COMPLEMENTARY_CATEGORIES = EnumSet.of(
            SkillCategory.CONTAINERS_ORCHESTRATION,
            SkillCategory.CICD_QUALITY,
            SkillCategory.DATA_MESSAGING,
            SkillCategory.CLOUD_IAC);

    private static final Set<String> ALTERNATIVE_LANGUAGE_ROOTS = Set.of(
            "java-core", "nodejs-backend", "python-core", "go-backend",
            "dotnet-backend", "rust-systems", "typescript", "mobile-cross");

    private static final Map<String, QuestBlueprint> BLUEPRINTS = Map.ofEntries(
            // Backend & API
            Map.entry("java-core", new QuestBlueprint(
                    "Forge the JVM Citadel", BossQuest.Difficulty.NORMAL, 260,
                    "Bootstrap a Java 21 or Kotlin Maven/Gradle service with reproducible wrappers and strict compilation.",
                    "pom.xml / build.gradle.kts",
                    List.of("Target Java 21 or Kotlin JVM", "Include Maven/Gradle wrapper", "Add JUnit 5 unit tests"))),
            Map.entry("spring-boot", new QuestBlueprint(
                    "Awaken the Spring Engine", BossQuest.Difficulty.NORMAL, 320,
                    "Build a production Spring Boot 3 or Ktor REST API exposing health probes and DTO validation.",
                    "backend/pom.xml",
                    List.of("Configure web starter and Actuator health probes", "Validate incoming DTOs", "Isolate service/domain layers"))),
            Map.entry("nodejs-backend", new QuestBlueprint(
                    "Tame the Async Conduit", BossQuest.Difficulty.NORMAL, 260,
                    "Stand up a typed Node.js HTTP API (Express, Fastify, NestJS, or Hono) with schema validation.",
                    "package.json",
                    List.of("Add Express, Fastify, NestJS, or Hono", "Validate request payloads with Zod", "Expose a readiness health endpoint"))),
            Map.entry("python-core", new QuestBlueprint(
                    "Weave the Pythonic Core", BossQuest.Difficulty.NORMAL, 260,
                    "Structure a clean Python project using pyproject.toml, type hints, and reproducible dependencies.",
                    "pyproject.toml",
                    List.of("Define project metadata in pyproject.toml", "Pin runtime and dev dependencies", "Add pytest unit tests"))),
            Map.entry("python-web", new QuestBlueprint(
                    "Ignite the FastAPI Reactor", BossQuest.Difficulty.NORMAL, 320,
                    "Ship a typed Python REST API with FastAPI, Django, or Flask using Pydantic validation.",
                    "pyproject.toml",
                    List.of("Configure FastAPI, Django, or Flask", "Enforce Pydantic request/response models", "Add API endpoint integration tests"))),
            Map.entry("go-backend", new QuestBlueprint(
                    "Unleash the Go Concurrency Core", BossQuest.Difficulty.NORMAL, 300,
                    "Build a fast Go service with go.mod, structured routing (Gin/Echo/Fiber/Chi), and table-driven tests.",
                    "go.mod",
                    List.of("Initialize go.mod targeting Go 1.22+", "Expose graceful-shutdown HTTP server", "Add *_test.go coverage"))),
            Map.entry("dotnet-backend", new QuestBlueprint(
                    "Forge the .NET Core Bastion", BossQuest.Difficulty.NORMAL, 300,
                    "Ship an ASP.NET Core 8/9 API with typed minimal endpoints, health checks, and xUnit tests.",
                    "App.csproj",
                    List.of("Target net8.0 or net9.0 Web SDK", "Configure health checks and OpenAPI", "Add xUnit/NUnit test project"))),
            Map.entry("rust-systems", new QuestBlueprint(
                    "Master the Borrow Checker", BossQuest.Difficulty.EPIC, 380,
                    "Build a zero-cost async Rust service using Cargo, Tokio, and Axum or Actix-web.",
                    "Cargo.toml",
                    List.of("Configure Tokio + Axum/Actix-web in Cargo.toml", "Enforce zero clippy warnings", "Include cargo test integration checks"))),
            Map.entry("graphql-grpc", new QuestBlueprint(
                    "Bind the Typed Contract Mesh", BossQuest.Difficulty.EPIC, 380,
                    "Expose a schema-first GraphQL, tRPC, or gRPC/Protobuf API contract with strict type generation.",
                    "schema.graphql / *.proto",
                    List.of("Add GraphQL, Apollo, tRPC, or gRPC dependency", "Define strongly typed schema/proto contract", "Verify contract resolvers in tests"))),
            Map.entry("api-security", new QuestBlueprint(
                    "Ward of the Stateless Sentinel", BossQuest.Difficulty.EPIC, 440,
                    "Harden API endpoints across any stack with JWT/OAuth2 auth, strict CORS allowlists, and rate limiting.",
                    "SecurityConfig / auth middleware",
                    List.of("Configure JWT/OAuth2 or Spring Security/Helmet", "Enforce explicit CORS allowlist & security headers", "Add boundary tests for 401/403/429 responses"))),

            // Frontend & Mobile
            Map.entry("typescript", new QuestBlueprint(
                    "Inscribe the JS / Type Grimoire", BossQuest.Difficulty.NORMAL, 260,
                    "Build a modern ES6+ JavaScript or strict TypeScript codebase with clean ESM modules and linting.",
                    "package.json / tsconfig.json",
                    List.of("Use modern ESM (\"type\": \"module\") or Vite/bundler setup", "Adopt strict TypeScript (\"strict\": true) for type-safety bonus", "Add lint and typecheck/build scripts"))),
            Map.entry("react", new QuestBlueprint(
                    "Weave the Reactive Interface", BossQuest.Difficulty.NORMAL, 300,
                    "Create an accessible, state-complete React interface covering loading, empty, and error views.",
                    "package.json",
                    List.of("Use modern React with semantic accessible controls", "Cover loading, empty, and error states", "Honor prefers-reduced-motion"))),
            Map.entry("nextjs", new QuestBlueprint(
                    "Conquer the App Router Spire", BossQuest.Difficulty.EPIC, 400,
                    "Ship a Next.js App Router application configured for standalone container deployment.",
                    "frontend/package.json",
                    List.of("Configure Next.js App Router", "Set output: 'standalone' in next.config.ts", "Pass lint and production build cleanly"))),
            Map.entry("tailwind-css", new QuestBlueprint(
                    "Craft the Design Token System", BossQuest.Difficulty.NORMAL, 260,
                    "Build a tokenized Tailwind CSS theme with accessible contrast and disciplined typography.",
                    "tailwind.config.ts",
                    List.of("Define CSS variable design tokens", "Configure responsive accessible layouts", "Maintain consistent spacing & icon system"))),
            Map.entry("vue-nuxt", new QuestBlueprint(
                    "Sculpt the Vue Composition Forge", BossQuest.Difficulty.NORMAL, 300,
                    "Build a typed Vue 3 or Nuxt application using Composition API and modular composables.",
                    "package.json",
                    List.of("Add Vue 3 or Nuxt with TypeScript", "Extract reusable composables", "Add Vitest component tests"))),
            Map.entry("angular", new QuestBlueprint(
                    "Command the Angular Citadel", BossQuest.Difficulty.NORMAL, 300,
                    "Ship a modern Angular app with standalone components, Signals/RxJS, and strict templates.",
                    "package.json",
                    List.of("Configure @angular/core standalone architecture", "Enable strictTemplates in tsconfig", "Cover core services with unit tests"))),
            Map.entry("svelte", new QuestBlueprint(
                    "Compile the Reactive Edge", BossQuest.Difficulty.NORMAL, 300,
                    "Deliver a lean Svelte / SvelteKit web app with server load functions and progressive enhancement.",
                    "package.json",
                    List.of("Configure Svelte or SvelteKit with TypeScript", "Use server load functions for data", "Verify build & typecheck in CI"))),
            Map.entry("state-data-layer", new QuestBlueprint(
                    "Architect the Client Cache Layer", BossQuest.Difficulty.NORMAL, 300,
                    "Manage server state and caching cleanly with TanStack Query, Redux Toolkit, Zustand, or Pinia.",
                    "package.json",
                    List.of("Integrate TanStack Query, Zustand, Redux Toolkit, or Pinia", "Handle stale/error/retry states cleanly", "Avoid redundant network waterfalls"))),
            Map.entry("mobile-cross", new QuestBlueprint(
                    "Launch the Cross-Platform Fleet", BossQuest.Difficulty.EPIC, 380,
                    "Build a cross-platform mobile client using React Native/Expo or Flutter with offline resilience.",
                    "package.json / pubspec.yaml",
                    List.of("Configure React Native/Expo or Flutter pubspec.yaml", "Structure navigation and state layer cleanly", "Add widget or component tests"))),

            // Data & Messaging
            Map.entry("postgresql", new QuestBlueprint(
                    "Bind the Relational Vault", BossQuest.Difficulty.NORMAL, 300,
                    "Persist transactional entities in SQL (PostgreSQL/MySQL/SQLite) using JPA, Prisma, Drizzle, EF Core, or SQLAlchemy.",
                    "pom.xml / package.json",
                    List.of("Configure relational DB driver or typed ORM", "Add versioned schema migrations", "Verify queries with integration tests"))),
            Map.entry("mongodb", new QuestBlueprint(
                    "Chart the Document Labyrinth", BossQuest.Difficulty.NORMAL, 300,
                    "Model hierarchical DAG/JSON documents in MongoDB with indexed canonical lookup keys.",
                    "pom.xml / package.json",
                    List.of("Add MongoDB driver or Mongoose/Spring Data Mongo", "Define compound/unique indexes", "Validate nested document schemas"))),
            Map.entry("redis", new QuestBlueprint(
                    "Harness the Sub-Millisecond Cache", BossQuest.Difficulty.EPIC, 360,
                    "Introduce Redis for atomic distributed rate-limit counters, sessions, or hot profile caching.",
                    "pom.xml / package.json",
                    List.of("Add Redis client (Spring Data Redis, ioredis, go-redis, redis-py)", "Use TTL-bound atomic operations", "Degrade gracefully on cache outage"))),
            Map.entry("apache-kafka", new QuestBlueprint(
                    "Tame the Event Maelstrom", BossQuest.Difficulty.LEGENDARY, 500,
                    "Emit and consume durable async events via Kafka, RabbitMQ, NATS, or BullMQ.",
                    "docker-compose.yml",
                    List.of("Integrate Kafka, RabbitMQ, NATS, or BullMQ", "Publish versioned domain event payloads", "Verify consumer idempotency in tests"))),
            Map.entry("search-vector-db", new QuestBlueprint(
                    "Index the Semantic Abyss", BossQuest.Difficulty.LEGENDARY, 480,
                    "Power full-text or vector similarity search with Elasticsearch, OpenSearch, pgvector, Qdrant, or Pinecone.",
                    "package.json / pyproject.toml",
                    List.of("Add Elasticsearch, OpenSearch, pgvector, Qdrant, or Pinecone client", "Define explicit index mappings or vector dimensions", "Add retrieval relevance test cases"))),

            // Containers, Cloud & CI/CD
            Map.entry("docker", new QuestBlueprint(
                    "Seal the Multi-Stage Forge", BossQuest.Difficulty.NORMAL, 320,
                    "Package your application with a multi-stage Dockerfile running as a non-root user.",
                    "Dockerfile",
                    List.of("Use multi-stage FROM ... AS build/runtime", "Switch to a dedicated non-root USER", "Use a slim, alpine, or distroless base image"))),
            Map.entry("kubernetes", new QuestBlueprint(
                    "Deploy & Autoscale the Cluster Hydra", BossQuest.Difficulty.LEGENDARY, 520,
                    "Write production Kubernetes manifests with health probes, security contexts, and autoscaling.",
                    "infra/k8s/hpa.yaml",
                    List.of("Define Deployment with readiness/liveness probes", "Enforce runAsNonRoot and drop ALL capabilities", "Add HorizontalPodAutoscaler (autoscaling/v2)"))),
            Map.entry("terraform", new QuestBlueprint(
                    "Carve the Declarative Monolith", BossQuest.Difficulty.EPIC, 440,
                    "Provision infrastructure declaratively with Terraform, OpenTofu, or Pulumi using pinned providers.",
                    "infra/terraform/versions.tf",
                    List.of("Pin required_version and provider constraints", "Add variable validation rules", "Export resource identifiers via outputs"))),
            Map.entry("aws-cloud", new QuestBlueprint(
                    "Fortify the Cloud S3 Vault", BossQuest.Difficulty.LEGENDARY, 520,
                    "Provision encrypted AWS resources with Public Access Block, TLS enforcement, and least-privilege IAM.",
                    "infra/terraform/s3.tf",
                    List.of("Enable S3 Public Access Block & SSE encryption", "Enforce DenyInsecureTransport TLS policy", "Scope IAM policy strictly to resource ARN"))),
            Map.entry("gcp-azure-cloud", new QuestBlueprint(
                    "Command the Multi-Cloud Horizon", BossQuest.Difficulty.LEGENDARY, 520,
                    "Integrate Google Cloud Platform or Microsoft Azure services with least-privilege IAM and IaC.",
                    "infra/terraform/cloud.tf",
                    List.of("Configure GCP or Azure SDK / Terraform provider", "Use workload identity or managed identity auth", "Provision encrypted storage or compute declaratively"))),
            Map.entry("github-actions", new QuestBlueprint(
                    "Ignite the Continuous Pipeline", BossQuest.Difficulty.NORMAL, 280,
                    "Automate linting, testing, and production builds on every pull request with GitHub Actions or GitLab CI.",
                    ".github/workflows/ci.yml",
                    List.of("Create CI pipeline (.github/workflows/ or .gitlab-ci.yml)", "Scope least-privilege token permissions", "Gate merges on test + build jobs"))),
            Map.entry("automated-testing", new QuestBlueprint(
                    "Defeat the Regression Leviathan", BossQuest.Difficulty.EPIC, 400,
                    "Establish automated unit, integration, and E2E tests wired into CI across your stack.",
                    ".github/workflows/ci.yml",
                    List.of("Add JUnit/Testcontainers, Vitest/Playwright, pytest, or go test suite", "Execute tests automatically in CI workflow", "Cover both happy paths and failure boundaries")))
    );

    public List<BossQuest> generateAllQuests(List<EvaluatedSkillNode> evaluatedNodes) {
        return generateQuests(evaluatedNodes, Integer.MAX_VALUE);
    }

    public List<BossQuest> generateQuests(List<EvaluatedSkillNode> evaluatedNodes, int maxQuests) {
        if (evaluatedNodes == null || evaluatedNodes.isEmpty() || maxQuests <= 0) {
            return List.of();
        }

        EnumSet<SkillCategory> activeCategories = EnumSet.noneOf(SkillCategory.class);
        for (EvaluatedSkillNode node : evaluatedNodes) {
            if (node.status() == NodeStatus.UNLOCKED && node.category() != null) {
                activeCategories.add(node.category());
            }
        }

        List<EvaluatedSkillNode> lockedCandidates = evaluatedNodes.stream()
                .filter(node -> node.status() != NodeStatus.UNLOCKED)
                .sorted(Comparator
                        .comparingInt((EvaluatedSkillNode n) -> priorityBucket(n, activeCategories))
                        .thenComparingInt(EvaluatedSkillNode::tier)
                        .thenComparing(Comparator.comparingInt(EvaluatedSkillNode::maxXp).reversed())
                        .thenComparing(EvaluatedSkillNode::id))
                .limit(maxQuests)
                .toList();

        List<BossQuest> quests = new ArrayList<>();
        for (EvaluatedSkillNode node : lockedCandidates) {
            QuestBlueprint blueprint = BLUEPRINTS.getOrDefault(node.id(), defaultBlueprint(node));
            boolean prerequisitesMet = node.status() == NodeStatus.AVAILABLE;
            quests.add(new BossQuest(
                    "boss-" + node.id(),
                    node.id(),
                    node.name(),
                    blueprint.bossTitle(),
                    blueprint.difficulty(),
                    blueprint.xpReward(),
                    blueprint.brief(),
                    blueprint.deliverableArtifact(),
                    blueprint.acceptanceCriteria(),
                    prerequisitesMet));
        }
        return List.copyOf(quests);
    }

    /**
     * Smart prioritization buckets:
     * 0 - AVAILABLE continuation/cross-cutting quest inside an active category (e.g. api-security for Java/Spring, nextjs for React)
     * 1 - AVAILABLE complementary engineering layer (Docker, CI/CD, SQL/Data, Cloud IaC)
     * 2 - AVAILABLE alternative language/framework root (Go, Rust, Python, .NET, etc.)
     * 3 - LOCKED quest inside an active category
     * 4 - LOCKED quest in other categories
     */
    private int priorityBucket(EvaluatedSkillNode node, Set<SkillCategory> activeCategories) {
        boolean inActiveCategory = activeCategories.contains(node.category());
        if (node.status() == NodeStatus.AVAILABLE) {
            if (inActiveCategory && !ALTERNATIVE_LANGUAGE_ROOTS.contains(node.id())) {
                return 0;
            }
            if (COMPLEMENTARY_CATEGORIES.contains(node.category())) {
                return 1;
            }
            return 2;
        }
        return inActiveCategory ? 3 : 4;
    }

    private QuestBlueprint defaultBlueprint(EvaluatedSkillNode node) {
        BossQuest.Difficulty difficulty = switch (node.tier()) {
            case 3 -> BossQuest.Difficulty.LEGENDARY;
            case 2 -> BossQuest.Difficulty.EPIC;
            default -> BossQuest.Difficulty.NORMAL;
        };
        return new QuestBlueprint(
                "Master of " + node.name(),
                difficulty,
                Math.max(250, node.maxXp() / 2),
                "Ship a public repository demonstrating production-grade " + node.name() + " practices.",
                "README.md",
                List.of("Add verifiable manifest configuration for " + node.name(), "Include automated tests"));
    }

    private record QuestBlueprint(
            String bossTitle,
            BossQuest.Difficulty difficulty,
            int xpReward,
            String brief,
            String deliverableArtifact,
            List<String> acceptanceCriteria) {
    }
}

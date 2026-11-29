package com.techtree.domain;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Generates actionable technical Boss Quests for locked and frontier (AVAILABLE) Skill Tree nodes.
 */
@Service
public class BossQuestGenerator {

    private static final Map<String, QuestBlueprint> BLUEPRINTS = Map.ofEntries(
            Map.entry("java-core", new QuestBlueprint(
                    "Forge the JVM Citadel", BossQuest.Difficulty.NORMAL, 250,
                    "Bootstrap a Java 21 Maven service with reproducible wrapper scripts and strict compilation.",
                    "pom.xml",
                    List.of("Target Java 21 in pom.xml", "Add Maven Wrapper (mvnw)", "Include at least one JUnit 5 test"))),
            Map.entry("spring-boot", new QuestBlueprint(
                    "Awaken the Spring Engine", BossQuest.Difficulty.NORMAL, 320,
                    "Build a production Spring Boot 3 REST API exposing Actuator health probes and bean validation.",
                    "backend/pom.xml",
                    List.of("Configure spring-boot-starter-web and actuator", "Expose /actuator/health readiness/liveness probes", "Add request DTO validation"))),
            Map.entry("spring-security", new QuestBlueprint(
                    "Ward of the Stateless Sentinel", BossQuest.Difficulty.EPIC, 420,
                    "Harden public and authenticated endpoints with stateless token verification, strict CORS, and rate limits.",
                    "SecurityConfig.java",
                    List.of("Add spring-boot-starter-security", "Configure explicit CORS origin allowlist", "Add MockMvc security boundary tests"))),
            Map.entry("nodejs-backend", new QuestBlueprint(
                    "Tame the Async Conduit", BossQuest.Difficulty.NORMAL, 260,
                    "Stand up a typed Node.js HTTP API with schema validation and clean error handling.",
                    "package.json",
                    List.of("Add Express, Fastify, or NestJS dependency", "Validate request payloads with Zod", "Add health endpoint"))),
            Map.entry("typescript", new QuestBlueprint(
                    "Inscribe the Type Grimoire", BossQuest.Difficulty.NORMAL, 250,
                    "Adopt strict TypeScript across your frontend or API contracts with zero implicit any.",
                    "package.json",
                    List.of("Enable strict mode in tsconfig.json", "Add typecheck script (tsc --noEmit)", "Share typed API contracts"))),
            Map.entry("react", new QuestBlueprint(
                    "Weave the Reactive Interface", BossQuest.Difficulty.NORMAL, 300,
                    "Create an accessible, state-complete React interface covering loading, empty, and error views.",
                    "package.json",
                    List.of("Add React 19 with accessible semantic controls", "Cover loading, empty, and error states", "Honor prefers-reduced-motion"))),
            Map.entry("nextjs", new QuestBlueprint(
                    "Conquer the App Router Spire", BossQuest.Difficulty.EPIC, 400,
                    "Ship a Next.js App Router application configured for standalone container deployment.",
                    "frontend/package.json",
                    List.of("Configure Next.js App Router with next/font", "Set output: 'standalone' in next.config.ts", "Pass next lint and next build cleanly"))),
            Map.entry("tailwind-css", new QuestBlueprint(
                    "Craft the Obsidian Design Tokens", BossQuest.Difficulty.NORMAL, 260,
                    "Build a tokenized Tailwind CSS theme with accessible contrast and custom easing curves.",
                    "tailwind.config.ts",
                    List.of("Define CSS variable design tokens", "Configure display, sans, and mono fonts", "Integrate Lucide icon system"))),
            Map.entry("postgresql", new QuestBlueprint(
                    "Bind the Relational Vault", BossQuest.Difficulty.NORMAL, 300,
                    "Persist transactional entities in PostgreSQL with parameterized queries and schema discipline.",
                    "pom.xml",
                    List.of("Add PostgreSQL driver + JPA or Prisma", "Disable open-in-view in production", "Verify queries with Testcontainers"))),
            Map.entry("mongodb", new QuestBlueprint(
                    "Chart the Document Labyrinth", BossQuest.Difficulty.NORMAL, 300,
                    "Model hierarchical DAG/JSON snapshots in MongoDB with indexed canonical keys.",
                    "pom.xml",
                    List.of("Add spring-boot-starter-data-mongodb or mongoose", "Index canonical lookup keys", "Persist nested snapshot documents"))),
            Map.entry("redis", new QuestBlueprint(
                    "Harness the Sub-Millisecond Cache", BossQuest.Difficulty.EPIC, 360,
                    "Introduce Redis for atomic distributed rate-limit counters and hot profile caching.",
                    "pom.xml",
                    List.of("Add Spring Data Redis or ioredis", "Use atomic expiry-bound operations", "Handle cache outage gracefully"))),
            Map.entry("apache-kafka", new QuestBlueprint(
                    "Tame the Event Maelstrom", BossQuest.Difficulty.LEGENDARY, 500,
                    "Emit and consume durable domain events through Apache Kafka in KRaft mode.",
                    "docker-compose.yml",
                    List.of("Add spring-kafka or kafkajs dependency", "Publish structured scan-completed domain events", "Verify consumer idempotency in tests"))),
            Map.entry("docker", new QuestBlueprint(
                    "Seal the Multi-Stage Forge", BossQuest.Difficulty.NORMAL, 320,
                    "Package your application with a multi-stage Dockerfile running as a non-root user.",
                    "Dockerfile",
                    List.of("Use multi-stage FROM ... AS build/runtime", "Switch to a dedicated non-root USER", "Use a slim or alpine runtime base image"))),
            Map.entry("kubernetes", new QuestBlueprint(
                    "Deploy & Autoscale the Cluster Hydra", BossQuest.Difficulty.LEGENDARY, 520,
                    "Write production Kubernetes manifests with health probes, security contexts, and autoscaling.",
                    "infra/k8s/hpa.yaml",
                    List.of("Define Deployment with readiness/liveness probes", "Enforce runAsNonRoot and drop ALL capabilities", "Add HorizontalPodAutoscaler (autoscaling/v2)"))),
            Map.entry("terraform", new QuestBlueprint(
                    "Carve the Declarative Monolith", BossQuest.Difficulty.EPIC, 440,
                    "Provision infrastructure declaratively with pinned Terraform providers, variables, and outputs.",
                    "infra/terraform/versions.tf",
                    List.of("Pin required_version and provider constraints", "Add variable validation rules", "Export resource identifiers via outputs.tf"))),
            Map.entry("aws-cloud", new QuestBlueprint(
                    "Fortify the Cloud S3 Vault", BossQuest.Difficulty.LEGENDARY, 520,
                    "Provision an encrypted S3 bucket with Public Access Block, TLS enforcement, and least-privilege IAM.",
                    "infra/terraform/s3.tf",
                    List.of("Enable all 4 aws_s3_bucket_public_access_block flags", "Enable SSE encryption and DenyInsecureTransport policy", "Scope IAM policy strictly to bucket ARN"))),
            Map.entry("github-actions", new QuestBlueprint(
                    "Ignite the Continuous Pipeline", BossQuest.Difficulty.NORMAL, 280,
                    "Automate linting, testing, and production builds on every pull request with GitHub Actions.",
                    ".github/workflows/ci.yml",
                    List.of("Create workflow under .github/workflows/", "Scope least-privilege GITHUB_TOKEN permissions", "Gate merges on test + build jobs"))),
            Map.entry("automated-testing", new QuestBlueprint(
                    "Defeat the Regression Leviathan", BossQuest.Difficulty.EPIC, 400,
                    "Establish automated unit and Testcontainers integration tests wired into CI.",
                    ".github/workflows/ci.yml",
                    List.of("Add Testcontainers or Playwright/Vitest suite", "Execute tests automatically in CI workflow", "Cover both happy paths and failure boundaries")))
    );

    public List<BossQuest> generateQuests(List<EvaluatedSkillNode> evaluatedNodes, int maxQuests) {
        if (evaluatedNodes == null || evaluatedNodes.isEmpty() || maxQuests <= 0) {
            return List.of();
        }

        List<EvaluatedSkillNode> lockedCandidates = evaluatedNodes.stream()
                .filter(node -> node.status() != NodeStatus.UNLOCKED)
                .sorted(Comparator
                        .comparing((EvaluatedSkillNode n) -> n.status() == NodeStatus.AVAILABLE ? 0 : 1)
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

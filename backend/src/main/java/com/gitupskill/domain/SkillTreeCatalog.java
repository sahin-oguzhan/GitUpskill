package com.gitupskill.domain;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Canonical Directed Acyclic Graph (DAG) catalog of GitUpskill skill nodes and prerequisite edges
 * covering 31 multi-domain core engineering competencies across 6 verticals.
 */
@Component
public class SkillTreeCatalog {

    private final Map<String, SkillNodeDefinition> nodesById;
    private final List<SkillNodeDefinition> orderedNodes;
    private final List<SkillEdge> edges;

    public SkillTreeCatalog() {
        List<SkillNodeDefinition> definitions = List.of(
                // === BACKEND & API ECOSYSTEM (10 nodes) ===
                new SkillNodeDefinition(
                        "java-core", "Java / Kotlin JVM", SkillCategory.BACKEND, 1, 220, 460,
                        List.of(), "Maven/Gradle JVM architecture, Java 17/21, and Kotlin engineering."),
                new SkillNodeDefinition(
                        "spring-boot", "Spring Boot & Ktor", SkillCategory.BACKEND, 2, 270, 540,
                        List.of("java-core"), "Production REST APIs, Actuator probes, Ktor services, and layered backends."),
                new SkillNodeDefinition(
                        "nodejs-backend", "Node.js APIs", SkillCategory.BACKEND, 1, 220, 460,
                        List.of(), "Server-side JavaScript/TypeScript services (Express, NestJS, Fastify, Hono)."),
                new SkillNodeDefinition(
                        "python-core", "Python Core", SkillCategory.BACKEND, 1, 220, 460,
                        List.of(), "Modern Python packaging (pyproject.toml, requirements) and typed backend modules."),
                new SkillNodeDefinition(
                        "python-web", "Python Web APIs", SkillCategory.BACKEND, 2, 270, 540,
                        List.of("python-core"), "Production Python web frameworks (FastAPI, Django, Flask, Litestar)."),
                new SkillNodeDefinition(
                        "go-backend", "Go Services", SkillCategory.BACKEND, 1, 250, 520,
                        List.of(), "Concurrent Go HTTP & microservice backends (Gin, Echo, Fiber, Chi)."),
                new SkillNodeDefinition(
                        "dotnet-backend", "C# / .NET Core", SkillCategory.BACKEND, 1, 250, 520,
                        List.of(), "Modern .NET 8/9 ASP.NET Core APIs, dependency injection, and minimal APIs."),
                new SkillNodeDefinition(
                        "rust-systems", "Rust Systems & Web", SkillCategory.BACKEND, 2, 270, 540,
                        List.of(), "Memory-safe Rust services and async runtimes (Tokio, Axum, Actix-web)."),
                new SkillNodeDefinition(
                        "graphql-grpc", "GraphQL & gRPC APIs", SkillCategory.BACKEND, 2, 260, 520,
                        List.of(), "Strongly typed GraphQL, Apollo, tRPC, and high-throughput gRPC/Protobuf contracts."),
                new SkillNodeDefinition(
                        "api-security", "API Security & Auth", SkillCategory.BACKEND, 3, 290, 560,
                        List.of(), "Stateless JWT/OAuth2/OIDC auth, Helmet/CORS hardening, and API rate limiting."),

                // === FRONTEND & MOBILE ECOSYSTEM (9 nodes) ===
                new SkillNodeDefinition(
                        "typescript", "JavaScript / TypeScript", SkillCategory.FRONTEND, 1, 220, 460,
                        List.of(), "Modern ES6+ JavaScript, bundlers (Vite/ESM), and strict TypeScript discipline."),
                new SkillNodeDefinition(
                        "react", "React", SkillCategory.FRONTEND, 2, 250, 500,
                        List.of("typescript"), "Component-driven UI engineering and accessible interactive state."),
                new SkillNodeDefinition(
                        "nextjs", "Next.js App Router", SkillCategory.FRONTEND, 3, 280, 540,
                        List.of("react"), "Hybrid SSR/RSC web apps, server routes, and standalone builds."),
                new SkillNodeDefinition(
                        "tailwind-css", "Tailwind CSS & UI", SkillCategory.FRONTEND, 2, 210, 440,
                        List.of(), "Tokenized styling systems, accessible primitives, and responsive layouts."),
                new SkillNodeDefinition(
                        "vue-nuxt", "Vue & Nuxt", SkillCategory.FRONTEND, 2, 250, 500,
                        List.of("typescript"), "Reactive Vue 3 Composition API and full-stack Nuxt applications."),
                new SkillNodeDefinition(
                        "angular", "Angular", SkillCategory.FRONTEND, 2, 250, 500,
                        List.of("typescript"), "Enterprise Angular standalone components, RxJS streams, and DI."),
                new SkillNodeDefinition(
                        "svelte", "Svelte & SvelteKit", SkillCategory.FRONTEND, 2, 250, 500,
                        List.of("typescript"), "Compiled reactive Svelte UIs and SvelteKit server-first apps."),
                new SkillNodeDefinition(
                        "state-data-layer", "State & Data Layer", SkillCategory.FRONTEND, 2, 230, 480,
                        List.of(), "Client cache & state architecture (TanStack Query, Redux Toolkit, Zustand, Pinia)."),
                new SkillNodeDefinition(
                        "mobile-cross", "Mobile (RN / Flutter)", SkillCategory.FRONTEND, 2, 260, 520,
                        List.of(), "Cross-platform native mobile apps with React Native, Expo, or Flutter."),

                // === DATA, CACHE & EVENT STREAMING (5 nodes) ===
                new SkillNodeDefinition(
                        "postgresql", "Relational SQL & ORMs", SkillCategory.DATA_MESSAGING, 1, 230, 480,
                        List.of(), "PostgreSQL, MySQL, SQLite, and typed ORMs (JPA, Prisma, Drizzle, EF Core, SQLAlchemy)."),
                new SkillNodeDefinition(
                        "mongodb", "MongoDB & Document DB", SkillCategory.DATA_MESSAGING, 1, 220, 460,
                        List.of(), "Flexible JSON/DAG document persistence, Mongoose/ODM, and indexing."),
                new SkillNodeDefinition(
                        "redis", "Redis Caching", SkillCategory.DATA_MESSAGING, 2, 230, 480,
                        List.of(), "Low-latency caching, distributed rate-limit counters, and pub/sub."),
                new SkillNodeDefinition(
                        "apache-kafka", "Event & Message Brokers", SkillCategory.DATA_MESSAGING, 3, 290, 560,
                        List.of(), "Event-driven architectures with Apache Kafka, RabbitMQ, NATS, or BullMQ."),
                new SkillNodeDefinition(
                        "search-vector-db", "Search & Vector DB", SkillCategory.DATA_MESSAGING, 3, 280, 540,
                        List.of(), "Full-text & semantic retrieval (Elasticsearch, OpenSearch, pgvector, Qdrant, Pinecone)."),

                // === CONTAINERS & ORCHESTRATION (2 nodes) ===
                new SkillNodeDefinition(
                        "docker", "Docker & Containers", SkillCategory.CONTAINERS_ORCHESTRATION, 1, 240, 500,
                        List.of(), "Reproducible multi-stage container builds, non-root images, and Compose stacks."),
                new SkillNodeDefinition(
                        "kubernetes", "Kubernetes & Scaling", SkillCategory.CONTAINERS_ORCHESTRATION, 3, 320, 600,
                        List.of("docker"), "Deployments, Services, health probes, security contexts, and HPA."),

                // === CLOUD & INFRASTRUCTURE AS CODE (3 nodes) ===
                new SkillNodeDefinition(
                        "terraform", "IaC (Terraform / Pulumi)", SkillCategory.CLOUD_IAC, 2, 280, 540,
                        List.of("docker"), "Declarative cloud provisioning with Terraform, OpenTofu, or Pulumi."),
                new SkillNodeDefinition(
                        "aws-cloud", "AWS Cloud & S3 / IAM", SkillCategory.CLOUD_IAC, 3, 300, 580,
                        List.of("terraform"), "AWS SDK, encrypted S3 buckets, presigned URLs, and least-privilege IAM."),
                new SkillNodeDefinition(
                        "gcp-azure-cloud", "GCP & Azure Cloud", SkillCategory.CLOUD_IAC, 3, 300, 580,
                        List.of("terraform"), "Google Cloud Platform & Microsoft Azure SDKs, IAM, and cloud resources."),

                // === CI/CD & QUALITY (2 nodes) ===
                new SkillNodeDefinition(
                        "github-actions", "CI/CD Pipelines", SkillCategory.CICD_QUALITY, 1, 230, 480,
                        List.of(), "Automated build, lint, container, and deployment pipelines (GitHub Actions & GitLab CI)."),
                new SkillNodeDefinition(
                        "automated-testing", "Automated Testing", SkillCategory.CICD_QUALITY, 2, 260, 540,
                        List.of("github-actions"), "Unit, integration, E2E, and Testcontainers suites (JUnit, Vitest, Playwright, pytest, go test).")
        );

        Map<String, SkillNodeDefinition> map = new LinkedHashMap<>();
        for (SkillNodeDefinition def : definitions) {
            if (map.put(def.id(), def) != null) {
                throw new IllegalStateException("Duplicate skill node ID in catalog: " + def.id());
            }
        }

        List<SkillEdge> derivedEdges = new ArrayList<>();
        for (SkillNodeDefinition def : definitions) {
            for (String prereq : def.prerequisites()) {
                if (!map.containsKey(prereq)) {
                    throw new IllegalStateException("Unknown prerequisite '" + prereq + "' for node '" + def.id() + "'");
                }
                derivedEdges.add(new SkillEdge(prereq, def.id()));
            }
        }

        validateAcyclic(map);

        this.nodesById = Collections.unmodifiableMap(map);
        this.orderedNodes = List.copyOf(definitions);
        this.edges = List.copyOf(derivedEdges);
    }

    public List<SkillNodeDefinition> allNodes() {
        return orderedNodes;
    }

    public List<SkillEdge> allEdges() {
        return edges;
    }

    public Optional<SkillNodeDefinition> findById(String skillId) {
        return Optional.ofNullable(nodesById.get(skillId));
    }

    private void validateAcyclic(Map<String, SkillNodeDefinition> map) {
        Map<String, Integer> visitState = new LinkedHashMap<>();
        for (String id : map.keySet()) {
            if (hasCycle(id, map, visitState)) {
                throw new IllegalStateException("Cycle detected in SkillTreeCatalog involving node: " + id);
            }
        }
    }

    private boolean hasCycle(String nodeId, Map<String, SkillNodeDefinition> map, Map<String, Integer> state) {
        int current = state.getOrDefault(nodeId, 0);
        if (current == 1) {
            return true;
        }
        if (current == 2) {
            return false;
        }
        state.put(nodeId, 1);
        for (String prereq : map.get(nodeId).prerequisites()) {
            if (hasCycle(prereq, map, state)) {
                return true;
            }
        }
        state.put(nodeId, 2);
        return false;
    }
}

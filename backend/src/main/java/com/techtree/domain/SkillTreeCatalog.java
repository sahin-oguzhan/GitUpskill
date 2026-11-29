package com.techtree.domain;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Canonical Directed Acyclic Graph (DAG) catalog of TechTree skill nodes and prerequisite edges.
 */
@Component
public class SkillTreeCatalog {

    private final Map<String, SkillNodeDefinition> nodesById;
    private final List<SkillNodeDefinition> orderedNodes;
    private final List<SkillEdge> edges;

    public SkillTreeCatalog() {
        List<SkillNodeDefinition> definitions = List.of(
                // Backend Track
                new SkillNodeDefinition(
                        "java-core", "Java Ecosystem", SkillCategory.BACKEND, 1, 200, 400,
                        List.of(), "Maven/Java project architecture and modern JVM standards."),
                new SkillNodeDefinition(
                        "spring-boot", "Spring Boot", SkillCategory.BACKEND, 2, 260, 500,
                        List.of("java-core"), "Production REST APIs, Actuator probes, and layered services."),
                new SkillNodeDefinition(
                        "spring-security", "Spring Security & Auth", SkillCategory.BACKEND, 3, 280, 520,
                        List.of("spring-boot"), "Stateless token contracts, OAuth2/JWT, CORS, and API hardening."),
                new SkillNodeDefinition(
                        "nodejs-backend", "Node.js APIs", SkillCategory.BACKEND, 1, 200, 420,
                        List.of(), "Server-side JavaScript/TypeScript services (Express, NestJS, Fastify)."),

                // Frontend Track
                new SkillNodeDefinition(
                        "typescript", "TypeScript", SkillCategory.FRONTEND, 1, 200, 400,
                        List.of(), "Type-safe application modeling and strict compiler discipline."),
                new SkillNodeDefinition(
                        "react", "React", SkillCategory.FRONTEND, 2, 240, 460,
                        List.of("typescript"), "Component-driven UI engineering and state management."),
                new SkillNodeDefinition(
                        "nextjs", "Next.js App Router", SkillCategory.FRONTEND, 3, 280, 520,
                        List.of("react"), "Hybrid SSR/RSC web apps, server routes, and standalone builds."),
                new SkillNodeDefinition(
                        "tailwind-css", "Tailwind CSS & UI Craft", SkillCategory.FRONTEND, 2, 200, 400,
                        List.of("react"), "Tokenized styling systems, accessible primitives, and responsive layouts."),

                // Data & Event Streaming Track
                new SkillNodeDefinition(
                        "postgresql", "PostgreSQL & SQL", SkillCategory.DATA_MESSAGING, 1, 220, 440,
                        List.of(), "Relational schemas, JPA/Prisma persistence, and transactional integrity."),
                new SkillNodeDefinition(
                        "mongodb", "MongoDB & Document Models", SkillCategory.DATA_MESSAGING, 1, 220, 440,
                        List.of(), "Flexible JSON/DAG document persistence and indexing."),
                new SkillNodeDefinition(
                        "redis", "Redis Caching", SkillCategory.DATA_MESSAGING, 2, 220, 440,
                        List.of("postgresql"), "Low-latency caching, distributed rate-limit counters, and pub/sub."),
                new SkillNodeDefinition(
                        "apache-kafka", "Apache Kafka Streaming", SkillCategory.DATA_MESSAGING, 3, 300, 560,
                        List.of("postgresql"), "Event-driven architectures, durable topics, and consumer groups."),

                // Containers & Orchestration Track
                new SkillNodeDefinition(
                        "docker", "Docker & Multi-Stage Builds", SkillCategory.CONTAINERS_ORCHESTRATION, 1, 240, 480,
                        List.of(), "Reproducible container builds, non-root images, and Compose stacks."),
                new SkillNodeDefinition(
                        "kubernetes", "Kubernetes & Autoscaling", SkillCategory.CONTAINERS_ORCHESTRATION, 3, 320, 600,
                        List.of("docker"), "Deployments, Services, health probes, security contexts, and HPA."),

                // Cloud & Infrastructure as Code Track
                new SkillNodeDefinition(
                        "terraform", "Terraform IaC", SkillCategory.CLOUD_IAC, 2, 280, 540,
                        List.of("docker"), "Declarative cloud provisioning, variables, outputs, and remote state."),
                new SkillNodeDefinition(
                        "aws-cloud", "AWS Cloud & S3 / IAM", SkillCategory.CLOUD_IAC, 3, 300, 580,
                        List.of("terraform"), "AWS SDK v2/v3, encrypted S3 buckets, presigned URLs, and least-privilege IAM."),

                // CI/CD & Quality Track
                new SkillNodeDefinition(
                        "github-actions", "GitHub Actions CI/CD", SkillCategory.CICD_QUALITY, 1, 220, 450,
                        List.of(), "Automated build, lint, container, and deployment pipelines."),
                new SkillNodeDefinition(
                        "automated-testing", "Automated Testing & Containers", SkillCategory.CICD_QUALITY, 2, 260, 500,
                        List.of("github-actions"), "Unit, integration, MockMvc, Playwright/Vitest, and Testcontainers suites.")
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

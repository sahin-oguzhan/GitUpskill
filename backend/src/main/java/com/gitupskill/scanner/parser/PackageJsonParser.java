package com.gitupskill.scanner.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
import com.gitupskill.scanner.ArtifactParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Safe package.json parser extracting TypeScript, frontend frameworks, Node APIs, data, cloud, and testing signals.
 */
@Component
public class PackageJsonParser implements ArtifactParser {

    private final ObjectMapper objectMapper;

    public PackageJsonParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.PACKAGE_JSON;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        if (lower.contains("node_modules/")) {
            return false;
        }
        return lower.equals("package.json") || lower.endsWith("/package.json");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(file.content());
        } catch (Exception ex) {
            return List.of();
        }
        if (root == null || !root.isObject()) {
            return List.of();
        }

        Set<String> deps = new HashSet<>();
        collectKeys(root.get("dependencies"), deps);
        collectKeys(root.get("devDependencies"), deps);
        collectKeys(root.get("peerDependencies"), deps);

        List<DetectedSkillSignal> signals = new ArrayList<>();

        boolean isEsmModule = "module".equalsIgnoreCase(root.path("type").asText(""));

        if (deps.contains("typescript")) {
            int tsBonus = 40 + (deps.contains("zod") || deps.contains("@types/node") ? 35 : 0);
            signals.add(signal("typescript", file, 200, tsBonus,
                    "TypeScript type-safe project configured in package.json"));
        } else if (isEsmModule
                || hasAny(deps,
                "vite", "webpack", "parcel", "rollup", "esbuild", "eslint", "@babel/core", "babel-loader",
                "react", "react-dom", "vue", "nuxt", "svelte", "@sveltejs/kit", "express", "fastify", "koa", "hono")) {
            int jsBonus = (isEsmModule || hasAny(deps, "vite", "esbuild", "eslint")) ? 25 : 0;
            signals.add(signal("typescript", file, 185, jsBonus,
                    jsBonus > 0 ? "Modern ES6+ JavaScript / bundler setup in package.json"
                            : "JavaScript application in package.json"));
        }

        if (deps.contains("react") || deps.contains("react-dom")) {
            signals.add(signal("react", file, 230, 30, "React UI framework"));
        }

        if (deps.contains("next")) {
            signals.add(signal("nextjs", file, 270, 40, "Next.js web application"));
        }

        if (deps.contains("tailwindcss") || deps.contains("@tailwindcss/postcss")) {
            int designBonus = deps.contains("lucide-react") || deps.contains("class-variance-authority") ? 45 : 0;
            signals.add(signal("tailwind-css", file, 200, designBonus,
                    designBonus > 0 ? "Tailwind CSS with component token utilities" : "Tailwind CSS styling"));
        }

        if (hasAny(deps, "vue", "nuxt")) {
            int nuxtBonus = deps.contains("nuxt") ? 45 : 15;
            signals.add(signal("vue-nuxt", file, 240, nuxtBonus,
                    deps.contains("nuxt") ? "Nuxt / Vue 3 full-stack application" : "Vue 3 reactive frontend"));
        }

        if (deps.contains("@angular/core")) {
            int ngBonus = hasAny(deps, "rxjs", "@ngrx/store") ? 45 : 15;
            signals.add(signal("angular", file, 240, ngBonus, "Angular enterprise frontend"));
        }

        if (hasAny(deps, "svelte", "@sveltejs/kit")) {
            int kitBonus = deps.contains("@sveltejs/kit") ? 45 : 15;
            signals.add(signal("svelte", file, 240, kitBonus,
                    deps.contains("@sveltejs/kit") ? "SvelteKit application" : "Svelte reactive UI"));
        }

        if (hasAny(deps, "@tanstack/react-query", "@tanstack/vue-query", "@reduxjs/toolkit", "zustand", "pinia", "@ngrx/store", "jotai", "recoil", "swr")) {
            signals.add(signal("state-data-layer", file, 220, 40, "Client state & cache layer (TanStack Query/Zustand/Redux/Pinia)"));
        }

        if (hasAny(deps, "react-native", "expo")) {
            int expoBonus = deps.contains("expo") ? 40 : 20;
            signals.add(signal("mobile-cross", file, 250, expoBonus, "React Native / Expo cross-platform mobile app"));
        }

        if (hasAny(deps, "express", "@nestjs/core", "fastify", "hono", "koa")) {
            signals.add(signal("nodejs-backend", file, 220, 35, "Node.js backend HTTP framework"));
        }

        if (hasAny(deps, "graphql", "@apollo/client", "@apollo/server", "@trpc/server", "@trpc/client", "@grpc/grpc-js", "urql")) {
            signals.add(signal("graphql-grpc", file, 250, 45, "GraphQL / Apollo / tRPC / gRPC API layer"));
        }

        if (hasAny(deps, "helmet", "jsonwebtoken", "jose", "passport", "next-auth", "@auth/core", "express-rate-limit", "@nestjs/passport", "@nestjs/jwt")) {
            signals.add(signal("api-security", file, 260, 45, "Node/TS API security (JWT/OAuth2/Helmet/Rate-Limit)"));
        }

        if (hasAny(deps, "pg", "mysql2", "better-sqlite3", "prisma", "@prisma/client", "drizzle-orm", "typeorm", "sequelize", "knex", "kysely")) {
            signals.add(signal("postgresql", file, 210, 40, "Relational SQL / ORM integration (Prisma/Drizzle/pg)"));
        }

        if (hasAny(deps, "mongoose", "mongodb")) {
            signals.add(signal("mongodb", file, 200, 30, "MongoDB driver / Mongoose ODM"));
        }

        if (hasAny(deps, "redis", "ioredis", "@upstash/redis")) {
            signals.add(signal("redis", file, 210, 30, "Redis caching client"));
        }

        if (hasAny(deps, "kafkajs", "amqplib", "bullmq", "nats")) {
            signals.add(signal("apache-kafka", file, 260, 40, "KafkaJS / RabbitMQ / BullMQ / NATS messaging"));
        }

        if (hasAny(deps, "@elastic/elasticsearch", "@opensearch-project/opensearch", "@qdrant/js-client-rest", "@pinecone-database/pinecone", "weaviate-ts-client")) {
            signals.add(signal("search-vector-db", file, 260, 45, "Search / Vector DB client in Node/TS"));
        }

        if (deps.stream().anyMatch(d -> d.startsWith("@aws-sdk/") || d.equals("aws-sdk"))) {
            int v3Bonus = deps.stream().anyMatch(d -> d.startsWith("@aws-sdk/")) ? 45 : 0;
            signals.add(signal("aws-cloud", file, 250, v3Bonus, "AWS SDK integration in Node/TypeScript"));
        }

        if (deps.stream().anyMatch(d -> d.startsWith("@google-cloud/") || d.startsWith("@azure/"))) {
            signals.add(signal("gcp-azure-cloud", file, 250, 45, "GCP / Azure SDK integration in Node/TypeScript"));
        }

        if (hasAny(deps, "@pulumi/pulumi", "@pulumi/aws", "@pulumi/gcp", "@pulumi/azure-native")) {
            signals.add(signal("terraform", file, 250, 45, "Pulumi Infrastructure as Code"));
        }

        if (hasAny(deps, "vitest", "jest", "@playwright/test", "cypress", "@testing-library/react")) {
            int e2eBonus = hasAny(deps, "@playwright/test", "cypress") ? 55 : 20;
            signals.add(signal("automated-testing", file, 210, e2eBonus, "Automated JS/TS testing framework"));
        }

        return signals;
    }

    private void collectKeys(JsonNode node, Set<String> target) {
        if (node != null && node.isObject()) {
            Iterator<String> names = node.fieldNames();
            while (names.hasNext()) {
                target.add(names.next().toLowerCase(Locale.ROOT));
            }
        }
    }

    private boolean hasAny(Set<String> deps, String... names) {
        for (String name : names) {
            if (deps.contains(name)) {
                return true;
            }
        }
        return false;
    }

    private DetectedSkillSignal signal(String skillId, ArtifactFile file, int base, int bonus, String summary) {
        return new DetectedSkillSignal(
                skillId, file.repositoryName(), file.filePath(), ArtifactType.PACKAGE_JSON, base, bonus, summary);
    }
}

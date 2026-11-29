package com.techtree.scanner.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.techtree.domain.ArtifactType;
import com.techtree.domain.DetectedSkillSignal;
import com.techtree.scanner.ArtifactFile;
import com.techtree.scanner.ArtifactParser;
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

        if (deps.contains("typescript")) {
            int tsBonus = deps.contains("zod") || deps.contains("@types/node") ? 35 : 0;
            signals.add(signal("typescript", file, 200, tsBonus, "TypeScript configured in package.json"));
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

        if (hasAny(deps, "express", "@nestjs/core", "fastify", "hono", "koa")) {
            signals.add(signal("nodejs-backend", file, 220, 35, "Node.js backend HTTP framework"));
        }

        if (hasAny(deps, "pg", "prisma", "@prisma/client", "drizzle-orm", "typeorm", "sequelize")) {
            signals.add(signal("postgresql", file, 200, 35, "SQL / ORM integration in Node.js"));
        }

        if (hasAny(deps, "mongoose", "mongodb")) {
            signals.add(signal("mongodb", file, 200, 30, "MongoDB driver / Mongoose ODM"));
        }

        if (hasAny(deps, "redis", "ioredis", "@upstash/redis")) {
            signals.add(signal("redis", file, 210, 30, "Redis caching client"));
        }

        if (hasAny(deps, "kafkajs")) {
            signals.add(signal("apache-kafka", file, 260, 30, "KafkaJS event streaming client"));
        }

        if (deps.stream().anyMatch(d -> d.startsWith("@aws-sdk/") || d.equals("aws-sdk"))) {
            int v3Bonus = deps.stream().anyMatch(d -> d.startsWith("@aws-sdk/")) ? 45 : 0;
            signals.add(signal("aws-cloud", file, 250, v3Bonus, "AWS SDK integration in Node/TypeScript"));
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

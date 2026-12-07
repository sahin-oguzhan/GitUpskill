package com.gitupskill.scanner.parser;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
import com.gitupskill.scanner.ArtifactParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses Rust Cargo.toml manifests for Tokio/Axum/Actix services, gRPC/GraphQL, persistence,
 * messaging, search/vector DBs, cloud SDKs, and testing signals.
 */
@Component
public class RustCargoParser implements ArtifactParser {

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.RUST_CARGO;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.equals("cargo.toml") || lower.endsWith("/cargo.toml");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String lower = file.content().toLowerCase(Locale.ROOT);
        if (!lower.contains("[package]") && !lower.contains("[workspace]") && !lower.contains("[dependencies]")) {
            return List.of();
        }

        List<DetectedSkillSignal> signals = new ArrayList<>();

        int rustBonus = containsAny(lower, "tokio", "axum", "actix-web", "rocket", "warp") ? 65 : 25;
        signals.add(signal("rust-systems", file, 250, rustBonus,
                rustBonus >= 65 ? "Async Rust service (Tokio/Axum/Actix)" : "Rust Cargo crate"));

        if (containsAny(lower, "tonic", "async-graphql", "juniper")) {
            signals.add(signal("graphql-grpc", file, 260, 50, "Rust gRPC (tonic) / GraphQL integration"));
        }

        if (containsAny(lower, "jsonwebtoken", "oauth2", "argon2", "tower-http")) {
            signals.add(signal("api-security", file, 260, 45, "Rust JWT / OAuth2 / Tower security"));
        }

        if (containsAny(lower, "sqlx", "diesel", "sea-orm", "tokio-postgres")) {
            signals.add(signal("postgresql", file, 220, 45, "Rust SQL (sqlx/Diesel/SeaORM) persistence"));
        }

        if (lower.contains("mongodb")) {
            signals.add(signal("mongodb", file, 220, 30, "Rust MongoDB driver"));
        }

        if (containsAny(lower, "redis", "deadpool-redis", "fred")) {
            signals.add(signal("redis", file, 220, 30, "Rust Redis client"));
        }

        if (containsAny(lower, "rdkafka", "lapin", "async-nats")) {
            signals.add(signal("apache-kafka", file, 270, 50, "Rust Kafka / RabbitMQ / NATS messaging"));
        }

        if (containsAny(lower, "elasticsearch", "qdrant-client", "opensearch")) {
            signals.add(signal("search-vector-db", file, 260, 45, "Rust Search / Vector DB client"));
        }

        if (lower.contains("aws-sdk-")) {
            signals.add(signal("aws-cloud", file, 250, 50, "Rust AWS SDK integration"));
        }

        if (containsAny(lower, "azure_", "google-cloud-")) {
            signals.add(signal("gcp-azure-cloud", file, 250, 45, "Rust GCP / Azure SDK integration"));
        }

        if (containsAny(lower, "testcontainers", "criterion", "proptest", "mockall")) {
            signals.add(signal("automated-testing", file, 220, 50, "Rust automated testing / benchmarking"));
        }

        return signals;
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private DetectedSkillSignal signal(String skillId, ArtifactFile file, int base, int bonus, String summary) {
        return new DetectedSkillSignal(
                skillId, file.repositoryName(), file.filePath(), ArtifactType.RUST_CARGO, base, bonus, summary);
    }
}

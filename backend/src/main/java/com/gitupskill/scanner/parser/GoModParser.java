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
 * Parses Go go.mod manifests for Go backend frameworks (Gin/Echo/Fiber/Chi), gRPC/GraphQL,
 * persistence, messaging, cloud SDKs, security, and testing signals.
 */
@Component
public class GoModParser implements ArtifactParser {

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.GO_MOD;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.equals("go.mod") || lower.endsWith("/go.mod");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String lower = file.content().toLowerCase(Locale.ROOT);
        if (!lower.contains("module ")) {
            return List.of();
        }

        List<DetectedSkillSignal> signals = new ArrayList<>();

        int goBonus = containsAny(lower, "gin-gonic/gin", "labstack/echo", "gofiber/fiber", "go-chi/chi") ? 60 : 20;
        signals.add(signal("go-backend", file, 240, goBonus,
                goBonus >= 60 ? "Go HTTP service (Gin/Echo/Fiber/Chi)" : "Go module service"));

        if (containsAny(lower, "google.golang.org/grpc", "99designs/gqlgen", "connectrpc.com/connect")) {
            signals.add(signal("graphql-grpc", file, 260, 50, "Go gRPC / GraphQL contract"));
        }

        if (containsAny(lower, "golang-jwt/jwt", "golang.org/x/oauth2", "casbin/casbin", "rs/cors")) {
            signals.add(signal("api-security", file, 260, 45, "Go JWT / OAuth2 / CORS security middleware"));
        }

        if (containsAny(lower, "jackc/pgx", "lib/pq", "gorm.io/", "jmoiron/sqlx", "go-sql-driver/mysql", "golang-migrate/migrate")) {
            int dbBonus = containsAny(lower, "jackc/pgx", "golang-migrate/migrate") ? 45 : 15;
            signals.add(signal("postgresql", file, 220, dbBonus, "Go SQL / pgx / GORM persistence"));
        }

        if (lower.contains("go.mongodb.org/mongo-driver")) {
            signals.add(signal("mongodb", file, 220, 30, "Go MongoDB official driver"));
        }

        if (containsAny(lower, "redis/go-redis", "go-redis/redis", "gomodule/redigo")) {
            signals.add(signal("redis", file, 220, 30, "Go Redis client"));
        }

        if (containsAny(lower, "ibm/sarama", "shopify/sarama", "confluent-kafka-go", "segmentio/kafka-go", "nats-io/nats.go", "rabbitmq/amqp091-go")) {
            signals.add(signal("apache-kafka", file, 270, 50, "Go Kafka / NATS / RabbitMQ event broker"));
        }

        if (containsAny(lower, "elastic/go-elasticsearch", "opensearch-project/opensearch-go", "qdrant/go-client")) {
            signals.add(signal("search-vector-db", file, 260, 45, "Go Elasticsearch / OpenSearch / Qdrant client"));
        }

        if (containsAny(lower, "aws/aws-sdk-go-v2", "aws/aws-sdk-go")) {
            int v2Bonus = lower.contains("aws-sdk-go-v2") ? 55 : 25;
            signals.add(signal("aws-cloud", file, 250, v2Bonus, "Go AWS SDK integration"));
        }

        if (containsAny(lower, "cloud.google.com/go", "azure/azure-sdk-for-go")) {
            signals.add(signal("gcp-azure-cloud", file, 250, 45, "Go GCP / Azure SDK integration"));
        }

        if (containsAny(lower, "stretchr/testify", "testcontainers/testcontainers-go")) {
            int testBonus = lower.contains("testcontainers-go") ? 75 : 30;
            signals.add(signal("automated-testing", file, 220, testBonus, "Go automated testing (testify/testcontainers)"));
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
                skillId, file.repositoryName(), file.filePath(), ArtifactType.GO_MOD, base, bonus, summary);
    }
}

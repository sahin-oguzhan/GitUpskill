package com.gitupskill.scanner.parser;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
import com.gitupskill.scanner.ArtifactParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses Gradle build scripts (build.gradle / build.gradle.kts) for Java/Kotlin, Spring Boot, Ktor,
 * persistence, messaging, APIs, cloud SDKs, and testing signals.
 */
@Component
public class GradleBuildParser implements ArtifactParser {

    private static final Pattern JVM_VERSION = Pattern.compile(
            "(?:jvmToolchain|JavaLanguageVersion\\.of|sourceCompatibility|targetCompatibility)\\s*\\(?\\s*['\"]?(?:1\\.)?(\\d{2})",
            Pattern.CASE_INSENSITIVE);

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.GRADLE_BUILD;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.equals("build.gradle")
                || lower.endsWith("/build.gradle")
                || lower.equals("build.gradle.kts")
                || lower.endsWith("/build.gradle.kts");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String content = file.content();
        String lower = content.toLowerCase(Locale.ROOT);
        if (!lower.contains("plugins") && !lower.contains("dependencies") && !lower.contains("repositories")) {
            return List.of();
        }

        List<DetectedSkillSignal> signals = new ArrayList<>();

        int jvmVersion = extractJvmVersion(content);
        boolean isKotlin = lower.contains("kotlin(\"jvm\")")
                || lower.contains("org.jetbrains.kotlin")
                || file.filePath().toLowerCase(Locale.ROOT).endsWith(".kts");
        int javaBonus = (jvmVersion >= 21 ? 60 : (jvmVersion >= 17 ? 35 : 0)) + (isKotlin ? 25 : 0);
        String jvmLabel = isKotlin ? "Gradle Kotlin/JVM project" : "Gradle Java project";
        if (jvmVersion > 0) {
            jvmLabel += " (JDK " + jvmVersion + ")";
        }
        signals.add(signal("java-core", file, 210, javaBonus, jvmLabel));

        if (containsAny(lower, "org.springframework.boot", "spring-boot-starter", "io.ktor:ktor-server")) {
            boolean ktor = lower.contains("io.ktor:ktor-server");
            int bonus = containsAny(lower, "spring-boot-starter-actuator", "spring-boot-starter-validation", "ktor-server-content-negotiation")
                    ? 55 : 15;
            signals.add(signal("spring-boot", file, 260, bonus,
                    ktor ? "Ktor JVM server application" : "Spring Boot Gradle service"));
        }

        if (containsAny(lower, "spring-boot-starter-security", "spring-security", "io.jsonwebtoken", "nimbus-jose-jwt", "ktor-server-auth")) {
            signals.add(signal("api-security", file, 270, 50, "JVM Security / JWT / OAuth2 dependencies"));
        }

        if (containsAny(lower, "spring-boot-starter-graphql", "io.grpc:", "grpc-kotlin", "com.netflix.graphql.dgs")) {
            signals.add(signal("graphql-grpc", file, 250, 45, "GraphQL / gRPC contract in Gradle"));
        }

        if (containsAny(lower, "org.postgresql", "mysql-connector", "spring-boot-starter-data-jpa", "org.jetbrains.exposed", "flyway", "liquibase", "jooq")) {
            int dbBonus = containsAny(lower, "flyway", "liquibase") ? 45 : 15;
            signals.add(signal("postgresql", file, 220, dbBonus, "Relational SQL / JPA / Exposed in Gradle"));
        }

        if (containsAny(lower, "spring-boot-starter-data-mongodb", "mongodb-driver")) {
            signals.add(signal("mongodb", file, 220, 30, "MongoDB integration in Gradle"));
        }

        if (containsAny(lower, "spring-boot-starter-data-redis", "lettuce-core", "jedis")) {
            signals.add(signal("redis", file, 220, 30, "Redis client in Gradle"));
        }

        if (containsAny(lower, "spring-kafka", "kafka-clients", "spring-boot-starter-amqp", "amqp-client")) {
            signals.add(signal("apache-kafka", file, 270, 45, "Kafka / AMQP event broker in Gradle"));
        }

        if (containsAny(lower, "elasticsearch", "opensearch", "io.qdrant")) {
            signals.add(signal("search-vector-db", file, 260, 40, "Search / Vector DB client in Gradle"));
        }

        if (containsAny(lower, "software.amazon.awssdk", "aws-java-sdk")) {
            signals.add(signal("aws-cloud", file, 260, 45, "AWS SDK integration in Gradle"));
        }

        if (containsAny(lower, "com.google.cloud", "com.azure")) {
            signals.add(signal("gcp-azure-cloud", file, 260, 45, "GCP / Azure SDK integration in Gradle"));
        }

        if (containsAny(lower, "testcontainers", "junit-jupiter", "spring-boot-starter-test", "io.kotest", "mockk")) {
            int testBonus = lower.contains("testcontainers") ? 75 : 25;
            signals.add(signal("automated-testing", file, 220, testBonus,
                    lower.contains("testcontainers") ? "Gradle JUnit/Kotest + Testcontainers" : "Automated Gradle test suite"));
        }

        return signals;
    }

    private int extractJvmVersion(String content) {
        Matcher m = JVM_VERSION.matcher(content);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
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
                skillId, file.repositoryName(), file.filePath(), ArtifactType.GRADLE_BUILD, base, bonus, summary);
    }
}

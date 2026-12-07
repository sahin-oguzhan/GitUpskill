package com.gitupskill.scanner.parser;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
import com.gitupskill.scanner.ArtifactParser;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * XXE-hardened Maven pom.xml parser detecting JVM, Spring, persistence, messaging, cloud, and testing signals.
 */
@Component
public class PomXmlParser implements ArtifactParser {

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.POM_XML;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.equals("pom.xml") || lower.endsWith("/pom.xml");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        Document doc = parseSecureXml(file.content());
        if (doc == null) {
            return List.of();
        }

        Set<String> coordinates = extractCoordinates(doc);
        int javaVersion = extractJavaVersion(doc);

        List<DetectedSkillSignal> signals = new ArrayList<>();

        int javaBonus = javaVersion >= 21 ? 60 : (javaVersion >= 17 ? 35 : 0);
        String javaSummary = javaVersion > 0
                ? "Maven project targeting Java " + javaVersion
                : "Maven Java project";
        signals.add(signal("java-core", file, 200, javaBonus, javaSummary));

        if (containsAny(coordinates, "spring-boot-starter", "spring-boot-dependencies")) {
            int springBonus = containsAny(coordinates, "spring-boot-starter-actuator", "spring-boot-starter-validation")
                    ? 50 : 0;
            signals.add(signal("spring-boot", file, 250, springBonus,
                    springBonus > 0 ? "Spring Boot with Actuator/Validation" : "Spring Boot application"));
        }

        if (containsAny(coordinates, "spring-boot-starter-security", "spring-security-core", "spring-security-oauth2", "jjwt", "nimbus-jose-jwt")) {
            signals.add(signal("api-security", file, 270, 50, "Spring Security / JWT / OAuth2 hardening"));
        }

        if (containsAny(coordinates, "spring-boot-starter-graphql", "io.grpc", "grpc-spring-boot-starter", "graphql-java")) {
            signals.add(signal("graphql-grpc", file, 260, 45, "GraphQL / gRPC contract in Maven"));
        }

        if (containsAny(coordinates, "org.postgresql:postgresql", "postgresql", "mysql-connector", "mariadb-java-client", "sqlite-jdbc", "spring-boot-starter-data-jpa", "jooq")) {
            int jpaBonus = containsAny(coordinates, "flyway", "liquibase", "org.postgresql:postgresql") ? 45 : 15;
            signals.add(signal("postgresql", file, 220, jpaBonus, "Relational SQL / Spring Data JPA persistence"));
        }

        if (containsAny(coordinates, "spring-boot-starter-data-mongodb", "mongodb-driver")) {
            signals.add(signal("mongodb", file, 220, 30, "Spring Data MongoDB / Mongo driver"));
        }

        if (containsAny(coordinates, "spring-boot-starter-data-redis", "lettuce-core", "jedis")) {
            signals.add(signal("redis", file, 220, 30, "Redis client / Spring Data Redis"));
        }

        if (containsAny(coordinates, "spring-kafka", "kafka-clients", "kafka-streams", "spring-boot-starter-amqp", "amqp-client")) {
            int streamBonus = containsAny(coordinates, "kafka-streams", "spring-kafka-test") ? 50 : 20;
            signals.add(signal("apache-kafka", file, 280, streamBonus, "Apache Kafka / AMQP event broker integration"));
        }

        if (containsAny(coordinates, "elasticsearch", "opensearch", "io.qdrant")) {
            signals.add(signal("search-vector-db", file, 260, 45, "Elasticsearch / OpenSearch / Qdrant client"));
        }

        if (containsAny(coordinates, "software.amazon.awssdk", "aws-java-sdk")) {
            int sdkV2Bonus = containsAny(coordinates, "software.amazon.awssdk") ? 50 : 0;
            signals.add(signal("aws-cloud", file, 260, sdkV2Bonus,
                    sdkV2Bonus > 0 ? "AWS SDK v2 cloud integration" : "AWS SDK integration"));
        }

        if (containsAny(coordinates, "com.google.cloud", "com.azure")) {
            signals.add(signal("gcp-azure-cloud", file, 260, 45, "GCP / Azure SDK integration in Maven"));
        }

        if (containsAny(coordinates, "testcontainers", "spring-boot-testcontainers", "spring-boot-starter-test", "junit-jupiter")) {
            int tcBonus = containsAny(coordinates, "testcontainers", "spring-boot-testcontainers") ? 70 : 0;
            signals.add(signal("automated-testing", file, 220, tcBonus,
                    tcBonus > 0 ? "JUnit + Testcontainers integration testing" : "Automated Maven test suite"));
        }

        return signals;
    }

    private Document parseSecureXml(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            return null;
        }
    }

    private Set<String> extractCoordinates(Document doc) {
        Set<String> coords = new HashSet<>();
        collectElementCoords(doc.getElementsByTagName("dependency"), coords);
        collectElementCoords(doc.getElementsByTagName("parent"), coords);
        collectElementCoords(doc.getElementsByTagName("plugin"), coords);
        return coords;
    }

    private void collectElementCoords(NodeList nodes, Set<String> coords) {
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element el) {
                String groupId = childText(el, "groupId").toLowerCase(Locale.ROOT);
                String artifactId = childText(el, "artifactId").toLowerCase(Locale.ROOT);
                if (!groupId.isEmpty()) {
                    coords.add(groupId);
                }
                if (!artifactId.isEmpty()) {
                    coords.add(artifactId);
                }
                if (!groupId.isEmpty() && !artifactId.isEmpty()) {
                    coords.add(groupId + ":" + artifactId);
                }
            }
        }
    }

    private int extractJavaVersion(Document doc) {
        for (String tag : List.of("java.version", "maven.compiler.release", "maven.compiler.target")) {
            NodeList list = doc.getElementsByTagName(tag);
            if (list.getLength() > 0) {
                String raw = list.item(0).getTextContent().trim();
                if (raw.startsWith("1.")) {
                    raw = raw.substring(2);
                }
                try {
                    return Integer.parseInt(raw.replaceAll("[^0-9]", ""));
                } catch (NumberFormatException ignored) {
                    // ignore non-numeric property placeholders
                }
            }
        }
        return 0;
    }

    private String childText(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        return list.getLength() > 0 && list.item(0).getTextContent() != null
                ? list.item(0).getTextContent().trim()
                : "";
    }

    private boolean containsAny(Set<String> coordinates, String... needles) {
        for (String coord : coordinates) {
            for (String needle : needles) {
                if (coord.contains(needle)) {
                    return true;
                }
            }
        }
        return false;
    }

    private DetectedSkillSignal signal(String skillId, ArtifactFile file, int base, int bonus, String summary) {
        return new DetectedSkillSignal(
                skillId, file.repositoryName(), file.filePath(), ArtifactType.POM_XML, base, bonus, summary);
    }
}

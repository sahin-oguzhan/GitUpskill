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
 * XXE-hardened C# / .NET (*.csproj) parser detecting ASP.NET Core, EF Core, messaging,
 * gRPC/GraphQL, security, cloud SDKs, and xUnit/NUnit testing signals.
 */
@Component
public class DotNetCsprojParser implements ArtifactParser {

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.DOTNET_CSPROJ;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        return normalizedPath.toLowerCase(Locale.ROOT).endsWith(".csproj");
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

        Element root = doc.getDocumentElement();
        String sdk = root != null ? root.getAttribute("Sdk").toLowerCase(Locale.ROOT) : "";
        Set<String> packages = extractPackageRefs(doc);
        String targetFramework = extractTargetFramework(doc);

        List<DetectedSkillSignal> signals = new ArrayList<>();

        boolean isWebSdk = sdk.contains("microsoft.net.sdk.web");
        boolean modernNet = targetFramework.contains("net8") || targetFramework.contains("net9") || targetFramework.contains("net10");
        int dotnetBonus = (isWebSdk ? 45 : 15) + (modernNet ? 30 : 0);
        signals.add(signal("dotnet-backend", file, 240, dotnetBonus,
                isWebSdk ? "ASP.NET Core web service (" + (targetFramework.isEmpty() ? ".NET" : targetFramework) + ")"
                        : "C# / .NET project"));

        if (containsAny(packages, "entityframeworkcore", "npgsql", "dapper", "microsoft.data.sqlclient", "pomelo.entityframeworkcore")) {
            int efBonus = containsAny(packages, "entityframeworkcore", "npgsql") ? 45 : 20;
            signals.add(signal("postgresql", file, 220, efBonus, "EF Core / Dapper relational SQL persistence"));
        }

        if (containsAny(packages, "mongodb.driver")) {
            signals.add(signal("mongodb", file, 220, 30, ".NET MongoDB driver"));
        }

        if (containsAny(packages, "stackexchange.redis", "microsoft.extensions.caching.stackexchange")) {
            signals.add(signal("redis", file, 220, 30, ".NET StackExchange.Redis caching"));
        }

        if (containsAny(packages, "confluent.kafka", "masstransit", "rabbitmq.client")) {
            signals.add(signal("apache-kafka", file, 270, 45, ".NET Kafka / MassTransit / RabbitMQ messaging"));
        }

        if (containsAny(packages, "hotchocolate", "grpc.aspnetcore", "graphql")) {
            signals.add(signal("graphql-grpc", file, 250, 45, ".NET GraphQL / gRPC APIs"));
        }

        if (containsAny(packages, "authentication.jwtbearer", "identity", "openiddict", "duende.identityserver")) {
            signals.add(signal("api-security", file, 260, 50, "ASP.NET Core JWT / OAuth2 / Identity security"));
        }

        if (containsAny(packages, "elastic.clients.elasticsearch", "opensearch.client", "qdrant.client")) {
            signals.add(signal("search-vector-db", file, 260, 45, ".NET Search / Vector DB integration"));
        }

        if (containsAny(packages, "awssdk.")) {
            signals.add(signal("aws-cloud", file, 250, 45, "AWS SDK for .NET integration"));
        }

        if (containsAny(packages, "azure.", "google.cloud.")) {
            signals.add(signal("gcp-azure-cloud", file, 250, 45, "Azure / GCP SDK for .NET integration"));
        }

        if (containsAny(packages, "xunit", "nunit", "mstest", "testcontainers")) {
            int testBonus = containsAny(packages, "testcontainers") ? 75 : 30;
            signals.add(signal("automated-testing", file, 220, testBonus, ".NET automated test suite (xUnit/NUnit)"));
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

    private Set<String> extractPackageRefs(Document doc) {
        Set<String> pkgs = new HashSet<>();
        NodeList nodes = doc.getElementsByTagName("PackageReference");
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element el) {
                String inc = el.getAttribute("Include").trim().toLowerCase(Locale.ROOT);
                if (!inc.isEmpty()) {
                    pkgs.add(inc);
                }
            }
        }
        return pkgs;
    }

    private String extractTargetFramework(Document doc) {
        for (String tag : List.of("TargetFramework", "TargetFrameworks")) {
            NodeList list = doc.getElementsByTagName(tag);
            if (list.getLength() > 0 && list.item(0).getTextContent() != null) {
                return list.item(0).getTextContent().trim().toLowerCase(Locale.ROOT);
            }
        }
        return "";
    }

    private boolean containsAny(Set<String> packages, String... needles) {
        for (String pkg : packages) {
            for (String needle : needles) {
                if (pkg.contains(needle)) {
                    return true;
                }
            }
        }
        return false;
    }

    private DetectedSkillSignal signal(String skillId, ArtifactFile file, int base, int bonus, String summary) {
        return new DetectedSkillSignal(
                skillId, file.repositoryName(), file.filePath(), ArtifactType.DOTNET_CSPROJ, base, bonus, summary);
    }
}

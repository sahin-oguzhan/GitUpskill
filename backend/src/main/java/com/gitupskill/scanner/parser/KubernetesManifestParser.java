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
 * Parses Kubernetes YAML manifests (Deployment, Service, HPA, Ingress, Probes, SecurityContext).
 */
@Component
public class KubernetesManifestParser implements ArtifactParser {

    private static final Pattern API_VERSION = Pattern.compile("(?m)^\\s*apiVersion\\s*:\\s*\\S+");
    private static final Pattern KIND_PATTERN = Pattern.compile("(?m)^\\s*kind\\s*:\\s*([A-Za-z0-9]+)");

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.KUBERNETES_MANIFEST;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".yaml") || lower.endsWith(".yml"))) {
            return false;
        }
        if (lower.startsWith(".github/workflows/")) {
            return false;
        }
        return lower.contains("/k8s/") || lower.startsWith("k8s/")
                || lower.contains("/kubernetes/") || lower.startsWith("kubernetes/")
                || lower.contains("/manifests/") || lower.startsWith("manifests/")
                || lower.contains("/helm/") || lower.startsWith("helm/")
                || lower.contains("/deploy/") || lower.startsWith("deploy/");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String content = file.content();
        if (!API_VERSION.matcher(content).find()) {
            return List.of();
        }

        List<String> kinds = new ArrayList<>();
        Matcher kindMatcher = KIND_PATTERN.matcher(content);
        while (kindMatcher.find()) {
            kinds.add(kindMatcher.group(1));
        }
        if (kinds.isEmpty()) {
            return List.of();
        }

        int bonus = 0;
        List<String> features = new ArrayList<>();
        if (kinds.contains("HorizontalPodAutoscaler")) {
            bonus += 70;
            features.add("HPA autoscaling");
        }
        if (content.contains("readinessProbe") || content.contains("livenessProbe")) {
            bonus += 45;
            features.add("health probes");
        }
        if (content.contains("runAsNonRoot") || content.contains("allowPrivilegeEscalation: false")) {
            bonus += 45;
            features.add("pod securityContext");
        }
        if (content.contains("limits:") && content.contains("requests:")) {
            bonus += 30;
            features.add("resource quotas");
        }

        String summary = "Kubernetes " + String.join("/", kinds)
                + (features.isEmpty() ? "" : " (" + String.join(", ", features) + ")");

        return List.of(new DetectedSkillSignal(
                "kubernetes",
                file.repositoryName(),
                file.filePath(),
                ArtifactType.KUBERNETES_MANIFEST,
                280,
                bonus,
                summary));
    }
}

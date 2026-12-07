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
 * Parses Flutter / Dart pubspec.yaml manifests for cross-platform mobile, state management,
 * GraphQL/gRPC, and Flutter test signals.
 */
@Component
public class FlutterPubspecParser implements ArtifactParser {

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.FLUTTER_PUBSPEC;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        return lower.equals("pubspec.yaml") || lower.endsWith("/pubspec.yaml");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String lower = file.content().toLowerCase(Locale.ROOT);
        if (!lower.contains("flutter:") && !lower.contains("sdk: flutter")) {
            return List.of();
        }

        List<DetectedSkillSignal> signals = new ArrayList<>();

        int mobileBonus = containsAny(lower, "go_router", "dio:", "freezed") ? 55 : 25;
        signals.add(signal("mobile-cross", file, 250, mobileBonus, "Flutter cross-platform mobile application"));

        if (containsAny(lower, "flutter_bloc", "riverpod", "flutter_riverpod", "provider:", "mobx")) {
            signals.add(signal("state-data-layer", file, 220, 40, "Flutter state architecture (Riverpod/Bloc/Provider)"));
        }

        if (containsAny(lower, "graphql_flutter", "ferry", "grpc:")) {
            signals.add(signal("graphql-grpc", file, 240, 35, "Flutter GraphQL / gRPC client"));
        }

        if (containsAny(lower, "flutter_test", "integration_test", "mocktail", "bloc_test")) {
            int testBonus = containsAny(lower, "integration_test", "bloc_test") ? 55 : 20;
            signals.add(signal("automated-testing", file, 210, testBonus, "Flutter widget & integration testing"));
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
                skillId, file.repositoryName(), file.filePath(), ArtifactType.FLUTTER_PUBSPEC, base, bonus, summary);
    }
}

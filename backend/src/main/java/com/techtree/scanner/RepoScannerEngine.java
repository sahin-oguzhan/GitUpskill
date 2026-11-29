package com.techtree.scanner;

import com.techtree.common.validation.GitHubUsername;
import com.techtree.domain.DetectedSkillSignal;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Coordinates repository discovery, manifest filtering, bounded download,
 * and execution of all 6 registered ArtifactParsers.
 */
@Service
public class RepoScannerEngine {

    private final GitHubRepoClient repoClient;
    private final List<ArtifactParser> parsers;
    private final ScannerProperties properties;

    public RepoScannerEngine(
            GitHubRepoClient repoClient,
            List<ArtifactParser> parsers,
            ScannerProperties properties) {
        this.repoClient = repoClient;
        this.parsers = List.copyOf(parsers);
        this.properties = properties;
    }

    public RepoScanOutput scanUserRepositories(GitHubUsername username, String optionalGitHubToken) {
        List<GitHubRepoClient.GitHubRepoSummary> repos = repoClient.listPublicRepositories(
                username, optionalGitHubToken, properties.getMaxReposPerScan());

        List<String> scannedRepoNames = new ArrayList<>();
        List<DetectedSkillSignal> allSignals = new ArrayList<>();

        for (GitHubRepoClient.GitHubRepoSummary repo : repos) {
            scannedRepoNames.add(repo.name());
            List<GitHubRepoClient.RepoTreeEntry> entries = repoClient.listRepositoryFiles(
                    username, repo.name(), repo.defaultBranch(), optionalGitHubToken);

            int parsedInRepo = 0;
            for (GitHubRepoClient.RepoTreeEntry entry : entries) {
                if (parsedInRepo >= properties.getMaxFilesPerRepo()) {
                    break;
                }
                if (entry.sizeBytes() > properties.getMaxFileBytes()) {
                    continue;
                }

                List<ArtifactParser> matchingParsers = findMatchingParsers(entry.path());
                if (matchingParsers.isEmpty()) {
                    continue;
                }

                Optional<String> maybeContent = repoClient.fetchFileContent(
                        username, repo.name(), entry.path(), optionalGitHubToken, properties.getMaxFileBytes());
                if (maybeContent.isEmpty()) {
                    continue;
                }

                parsedInRepo++;
                ArtifactFile file = new ArtifactFile(repo.name(), entry.path(), maybeContent.get());
                for (ArtifactParser parser : matchingParsers) {
                    allSignals.addAll(parser.parse(file));
                }
            }
        }

        return new RepoScanOutput(List.copyOf(scannedRepoNames), List.copyOf(allSignals));
    }

    public List<DetectedSkillSignal> parseLocalArtifacts(List<ArtifactFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<DetectedSkillSignal> signals = new ArrayList<>();
        for (ArtifactFile file : files) {
            for (ArtifactParser parser : findMatchingParsers(file.filePath())) {
                signals.addAll(parser.parse(file));
            }
        }
        return List.copyOf(signals);
    }

    private List<ArtifactParser> findMatchingParsers(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return List.of();
        }
        String normalized = filePath.replace('\\', '/');
        List<ArtifactParser> matches = new ArrayList<>();
        for (ArtifactParser parser : parsers) {
            if (parser.supportsPath(normalized)) {
                matches.add(parser);
            }
        }
        return matches;
    }

    public record RepoScanOutput(
            List<String> scannedRepositories,
            List<DetectedSkillSignal> signals) {
    }
}

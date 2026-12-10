package com.gitupskill.domain;

import com.gitupskill.scanner.GitHubRepoClient.GitHubAccountMetrics;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Evaluates raw artifact parser signals into Skill Tree node mastery,
 * inferred DAG prerequisite consistency, diminishing-returns XP,
 * depth-first Track Specialization bonuses, developer level, and RPG character rank.
 */
@Service
public class XpCalculationEngine {

    private static final double INFERRED_PREREQ_BASE_RATIO = 0.65;
    private static final double MASTERY_OVERFLOW_RATIO = 0.25;
    private static final double MAX_SINGLE_REPO_NODE_RATIO = 0.60;
    private static final int SUSTAINED_REPO_MIN_POINTS = 150;

    private final SkillTreeCatalog catalog;

    public XpCalculationEngine(SkillTreeCatalog catalog) {
        this.catalog = catalog;
    }

    public XpEvaluationResult evaluate(List<DetectedSkillSignal> signals) {
        return evaluate(signals, GitHubAccountMetrics.EMPTY);
    }

    public XpEvaluationResult evaluate(List<DetectedSkillSignal> signals, GitHubAccountMetrics accountMetrics) {
        GitHubAccountMetrics metrics = accountMetrics == null ? GitHubAccountMetrics.EMPTY : accountMetrics;
        Map<String, List<DetectedSkillSignal>> signalsBySkill = new HashMap<>();
        Map<String, Integer> pointsByRepo = new HashMap<>();
        if (signals != null) {
            for (DetectedSkillSignal signal : signals) {
                if (signal != null && catalog.findById(signal.skillId()).isPresent()) {
                    signalsBySkill.computeIfAbsent(signal.skillId(), k -> new ArrayList<>()).add(signal);
                    if (signal.repositoryName() != null && !signal.repositoryName().isBlank()) {
                        pointsByRepo.merge(signal.repositoryName(), signal.totalPoints(), Integer::sum);
                    }
                }
            }
        }

        // Transitive DAG prerequisite inference: if a higher-tier node is detected (e.g., nextjs),
        // automatically synthesize low-base inferred evidence for any missing prerequisite (react -> typescript)
        // so there are never orphan unlocked nodes disconnected from their parent branch.
        synthesizeInferredPrerequisites(signalsBySkill);

        // First pass: calculate per-node XP & identify unlocked node IDs
        Map<String, NodeXpAccumulator> xpByNode = new HashMap<>();
        Set<String> unlockedIds = new HashSet<>();

        for (SkillNodeDefinition def : catalog.allNodes()) {
            List<DetectedSkillSignal> nodeSignals = signalsBySkill.getOrDefault(def.id(), List.of());
            if (nodeSignals.isEmpty()) {
                xpByNode.put(def.id(), new NodeXpAccumulator(0, List.of()));
                continue;
            }

            // Pick strongest signal per repository to prevent duplicate-file XP farming
            Map<String, DetectedSkillSignal> bestPerRepo = new LinkedHashMap<>();
            for (DetectedSkillSignal sig : nodeSignals) {
                bestPerRepo.merge(sig.repositoryName(), sig,
                        (existing, incoming) -> incoming.totalPoints() > existing.totalPoints() ? incoming : existing);
            }

            List<DetectedSkillSignal> rankedRepoSignals = bestPerRepo.values().stream()
                    .sorted(Comparator.comparingInt(DetectedSkillSignal::totalPoints).reversed()
                            .thenComparing(DetectedSkillSignal::repositoryName))
                    .toList();

            int accumulatedXp = 0;
            int rawTotalBeforeCap = 0;
            List<SkillEvidence> evidences = new ArrayList<>();
            int singleRepoCap = Math.max(1, (int) Math.round(def.maxXp() * MAX_SINGLE_REPO_NODE_RATIO));
            for (int i = 0; i < rankedRepoSignals.size(); i++) {
                DetectedSkillSignal sig = rankedRepoSignals.get(i);
                double multiplier = switch (i) {
                    case 0 -> 1.0;
                    case 1 -> 0.55;
                    default -> 0.40;
                };
                int rawAward = (int) Math.round(sig.totalPoints() * multiplier);
                rawTotalBeforeCap += rawAward;
                int remainingCap = Math.max(0, def.maxXp() - accumulatedXp);
                int nodeContribution = Math.min(Math.min(rawAward, singleRepoCap), remainingCap);
                accumulatedXp += nodeContribution;

                int displayedXp = nodeContribution > 0
                        ? nodeContribution
                        : Math.max(1, (int) Math.round(rawAward * MASTERY_OVERFLOW_RATIO));

                evidences.add(new SkillEvidence(
                        sig.repositoryName(),
                        sig.filePath(),
                        sig.artifactType(),
                        displayedXp,
                        sig.evidenceSummary()));
            }

            if (accumulatedXp > 0) {
                unlockedIds.add(def.id());
            }
            xpByNode.put(def.id(), new NodeXpAccumulator(accumulatedXp, List.copyOf(evidences)));
        }

        // Second pass: evaluate DAG status (UNLOCKED / AVAILABLE / LOCKED), mastery, & track coverage
        List<EvaluatedSkillNode> evaluatedNodes = new ArrayList<>();
        int highMasteryCount = 0;
        double effectiveBreadthNodes = 0.0;
        Set<SkillCategory> unlockedTracks = EnumSet.noneOf(SkillCategory.class);
        Set<String> testedRepos = new HashSet<>();
        Set<String> ciRepos = new HashSet<>();
        if (signals != null) {
            for (DetectedSkillSignal sig : signals) {
                if (sig == null || sig.repositoryName() == null || sig.repositoryName().isBlank()) {
                    continue;
                }
                if ("automated-testing".equals(sig.skillId()) && sig.totalPoints() >= SUSTAINED_REPO_MIN_POINTS) {
                    testedRepos.add(sig.repositoryName());
                }
                if ("github-actions".equals(sig.skillId()) && sig.totalPoints() >= SUSTAINED_REPO_MIN_POINTS) {
                    ciRepos.add(sig.repositoryName());
                }
            }
        }

        for (SkillNodeDefinition def : catalog.allNodes()) {
            NodeXpAccumulator acc = xpByNode.get(def.id());
            int xp = acc.xp();
            int masteryLevel = computeMasteryLevel(xp, def.maxXp());

            NodeStatus status;
            if (unlockedIds.contains(def.id())) {
                status = NodeStatus.UNLOCKED;
                if (masteryLevel >= 2) {
                    unlockedTracks.add(def.category());
                    effectiveBreadthNodes += 1.0;
                } else {
                    effectiveBreadthNodes += 0.25;
                }
            } else if (def.prerequisites().isEmpty() || unlockedIds.containsAll(def.prerequisites())) {
                status = NodeStatus.AVAILABLE;
            } else {
                status = NodeStatus.LOCKED;
            }

            if (masteryLevel >= 4) {
                highMasteryCount++;
            }

            evaluatedNodes.add(new EvaluatedSkillNode(
                    def.id(),
                    def.name(),
                    def.category(),
                    def.tier(),
                    status,
                    xp,
                    def.maxXp(),
                    masteryLevel,
                    def.prerequisites(),
                    def.summary(),
                    acc.evidences()));
        }

        // Axis 1: Competence Breadth (0-100) scaled against actual catalog size, capped <= 1,200 XP
        double totalNodes = Math.max(1.0, catalog.allNodes().size());
        double skillCoveragePts = Math.min(65.0, (effectiveBreadthNodes / totalNodes) * 65.0);
        double trackCoveragePts = (unlockedTracks.size() / (double) SkillCategory.values().length) * 35.0;
        int breadthScore = (int) Math.min(100, Math.round(skillCoveragePts + trackCoveragePts));
        int breadthXp = (int) Math.round(breadthScore * 12.0);

        // Axis 2: Engineering Depth & Impact (0-100)
        long meaningfulRepoCount = pointsByRepo.values().stream()
                .filter(pts -> pts >= SUSTAINED_REPO_MIN_POINTS)
                .count();
        int originalRepos = Math.max(metrics.originalNonForkReposCount(), (int) meaningfulRepoCount);

        double repoVolumePts = Math.min(34.0,
                13.5 * Math.log10(1.0 + originalRepos) + Math.min(15.0, meaningfulRepoCount) * 0.5);
        double craftPts = Math.min(14.0, testedRepos.size() * 1.4)
                + Math.min(8.0, ciRepos.size() * 1.0)
                + Math.min(6.0, highMasteryCount * 0.75);
        double tenurePts = Math.min(15.0, Math.max(0, metrics.accountAgeYears()) * 1.8);
        double starIndependentDepth = Math.min(75.0, repoVolumePts + craftPts + tenurePts);

        double impactPts = (metrics.totalStars() >= 10 ? Math.min(15.0, 3.0 * Math.log10(metrics.totalStars())) : 0.0)
                + (metrics.totalForks() >= 5 ? Math.min(5.0, 1.1 * Math.log10(metrics.totalForks())) : 0.0)
                + (metrics.followersCount() >= 10 ? Math.min(5.0, 1.1 * Math.log10(metrics.followersCount())) : 0.0);

        int depthScore = (int) Math.min(100, Math.round(starIndependentDepth + impactPts));

        // Convex star-independent engineering depth XP + optional logarithmic community impact XP
        int engineeringDepthXp = (int) Math.round(2.05 * starIndependentDepth * starIndependentDepth);
        int starImpactXp = metrics.totalStars() >= 10
                ? (int) Math.round(350.0 * Math.pow(Math.log10(metrics.totalStars()), 1.85))
                : 0;
        int forkImpactXp = metrics.totalForks() >= 5
                ? (int) Math.round(180.0 * Math.pow(Math.log10(metrics.totalForks()), 1.70))
                : 0;
        int followerImpactXp = metrics.followersCount() >= 10
                ? (int) Math.round(200.0 * Math.pow(Math.log10(metrics.followersCount()), 1.60))
                : 0;

        int totalImpactXp = starImpactXp + forkImpactXp + followerImpactXp;
        int totalXp = breadthXp + engineeringDepthXp + totalImpactXp;

        int level = computeLevel(totalXp);
        int currentFloor = xpRequiredForLevel(level);
        int nextLevelXp = xpRequiredForLevel(level + 1);
        int span = Math.max(1, nextLevelXp - currentFloor);
        int progressPercent = (int) Math.min(100, Math.round(((totalXp - currentFloor) * 100.0) / span));
        CharacterRank rank = CharacterRank.fromLevelAndDepth(level, depthScore);

        return new XpEvaluationResult(
                totalXp,
                level,
                currentFloor,
                nextLevelXp,
                progressPercent,
                rank,
                unlockedIds.size(),
                evaluatedNodes.size(),
                List.copyOf(evaluatedNodes),
                breadthScore,
                depthScore,
                breadthXp,
                engineeringDepthXp,
                totalImpactXp,
                Math.max(metrics.publicReposCount(), (int) meaningfulRepoCount),
                metrics.totalStars(),
                metrics.accountAgeYears());
    }

    private void synthesizeInferredPrerequisites(Map<String, List<DetectedSkillSignal>> signalsBySkill) {
        Deque<String> queue = new ArrayDeque<>(signalsBySkill.keySet());
        while (!queue.isEmpty()) {
            String childId = queue.poll();
            SkillNodeDefinition childDef = catalog.findById(childId).orElse(null);
            if (childDef == null || childDef.prerequisites().isEmpty()) {
                continue;
            }
            DetectedSkillSignal strongestChild = signalsBySkill.get(childId).stream()
                    .max(Comparator.comparingInt(DetectedSkillSignal::totalPoints))
                    .orElse(null);
            if (strongestChild == null) {
                continue;
            }

            for (String prereqId : childDef.prerequisites()) {
                if (signalsBySkill.containsKey(prereqId)) {
                    continue;
                }
                SkillNodeDefinition prereqDef = catalog.findById(prereqId).orElse(null);
                if (prereqDef == null) {
                    continue;
                }
                int inferredBase = Math.max(60, (int) Math.round(prereqDef.baseXp() * INFERRED_PREREQ_BASE_RATIO));
                DetectedSkillSignal inferred = new DetectedSkillSignal(
                        prereqId,
                        strongestChild.repositoryName(),
                        strongestChild.filePath(),
                        ArtifactType.REPO_METADATA,
                        inferredBase,
                        0,
                        "Inferred prerequisite via " + childDef.name());
                signalsBySkill.computeIfAbsent(prereqId, k -> new ArrayList<>()).add(inferred);
                queue.add(prereqId);
            }
        }
    }

    /**
     * 4-layer recalibrated quadratic XP threshold across 6 rank tiers:
     * Bronze (L1=0, L2=390), Silver (L3=960, L4=1710), Gold (L5=2640, L6=3750),
     * Platinum (L7=5040, L8=6510), Diamond (L9=8160, L10=9990), Grand Architect (L11=12000+).
     */
    public static int xpRequiredForLevel(int level) {
        if (level <= 1) {
            return 0;
        }
        int n = level - 1;
        return (90 * n * n) + (300 * n);
    }

    public static int computeLevel(int totalXp) {
        int clampedXp = Math.max(0, totalXp);
        int level = 1;
        while (clampedXp >= xpRequiredForLevel(level + 1) && level < 50) {
            level++;
        }
        return level;
    }

    private static int computeMasteryLevel(int xp, int maxXp) {
        if (xp <= 0 || maxXp <= 0) {
            return 0;
        }
        double ratio = (double) xp / maxXp;
        if (ratio >= 0.90) {
            return 5;
        }
        if (ratio >= 0.70) {
            return 4;
        }
        if (ratio >= 0.50) {
            return 3;
        }
        if (ratio >= 0.30) {
            return 2;
        }
        return 1;
    }

    private record NodeXpAccumulator(int xp, List<SkillEvidence> evidences) {
    }

    public record XpEvaluationResult(
            int totalXp,
            int level,
            int currentLevelFloorXp,
            int nextLevelXp,
            int progressPercent,
            CharacterRank characterRank,
            int unlockedNodesCount,
            int totalNodesCount,
            List<EvaluatedSkillNode> nodes,
            int breadthScore,
            int depthScore,
            int breadthXp,
            int depthXp,
            int impactXp,
            int publicReposCount,
            long totalStars,
            int accountAgeYears) {
    }
}

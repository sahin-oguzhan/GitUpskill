package com.gitupskill.domain;

import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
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
    private static final int MASTERY_FIVE_DEPTH_BONUS = 120;
    private static final int TRACK_SPECIALIZATION_BONUS_PER_NODE = 220;

    private final SkillTreeCatalog catalog;

    public XpCalculationEngine(SkillTreeCatalog catalog) {
        this.catalog = catalog;
    }

    public XpEvaluationResult evaluate(List<DetectedSkillSignal> signals) {
        Map<String, List<DetectedSkillSignal>> signalsBySkill = new HashMap<>();
        if (signals != null) {
            for (DetectedSkillSignal signal : signals) {
                if (signal != null && catalog.findById(signal.skillId()).isPresent()) {
                    signalsBySkill.computeIfAbsent(signal.skillId(), k -> new ArrayList<>()).add(signal);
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
            List<SkillEvidence> evidences = new ArrayList<>();
            for (int i = 0; i < rankedRepoSignals.size(); i++) {
                DetectedSkillSignal sig = rankedRepoSignals.get(i);
                double multiplier = switch (i) {
                    case 0 -> 1.0;
                    case 1 -> 0.55;
                    default -> 0.30;
                };
                int rawAward = (int) Math.round(sig.totalPoints() * multiplier);
                int remainingCap = Math.max(0, def.maxXp() - accumulatedXp);
                int awarded = Math.min(rawAward, remainingCap);
                accumulatedXp += awarded;

                evidences.add(new SkillEvidence(
                        sig.repositoryName(),
                        sig.filePath(),
                        sig.artifactType(),
                        awarded,
                        sig.evidenceSummary()));
            }

            if (accumulatedXp > 0) {
                unlockedIds.add(def.id());
            }
            xpByNode.put(def.id(), new NodeXpAccumulator(accumulatedXp, List.copyOf(evidences)));
        }

        // Second pass: evaluate DAG status (UNLOCKED / AVAILABLE / LOCKED), mastery, & depth bonuses
        List<EvaluatedSkillNode> evaluatedNodes = new ArrayList<>();
        int nodeXpSum = 0;
        int masteryFiveCount = 0;
        Map<SkillCategory, Integer> highMasteryByTrack = new EnumMap<>(SkillCategory.class);

        for (SkillNodeDefinition def : catalog.allNodes()) {
            NodeXpAccumulator acc = xpByNode.get(def.id());
            int xp = acc.xp();
            nodeXpSum += xp;

            NodeStatus status;
            if (unlockedIds.contains(def.id())) {
                status = NodeStatus.UNLOCKED;
            } else if (def.prerequisites().isEmpty() || unlockedIds.containsAll(def.prerequisites())) {
                status = NodeStatus.AVAILABLE;
            } else {
                status = NodeStatus.LOCKED;
            }

            int masteryLevel = computeMasteryLevel(xp, def.maxXp());
            if (masteryLevel >= 4) {
                highMasteryByTrack.merge(def.category(), 1, Integer::sum);
            }
            if (masteryLevel == 5) {
                masteryFiveCount++;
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

        // Depth-first bonuses: reward deep mastery (4-5) in a focused track rather than shallow breadth
        int trackSpecializationBonus = 0;
        for (int masteredInTrack : highMasteryByTrack.values()) {
            if (masteredInTrack >= 2) {
                trackSpecializationBonus += masteredInTrack * TRACK_SPECIALIZATION_BONUS_PER_NODE;
            }
        }
        int depthMasteryBonus = masteryFiveCount * MASTERY_FIVE_DEPTH_BONUS;
        int totalXp = nodeXpSum + trackSpecializationBonus + depthMasteryBonus;

        int level = computeLevel(totalXp);
        int currentFloor = xpRequiredForLevel(level);
        int nextLevelXp = xpRequiredForLevel(level + 1);
        int span = Math.max(1, nextLevelXp - currentFloor);
        int progressPercent = (int) Math.min(100, Math.round(((totalXp - currentFloor) * 100.0) / span));
        CharacterRank rank = CharacterRank.fromLevel(level);

        return new XpEvaluationResult(
                totalXp,
                level,
                currentFloor,
                nextLevelXp,
                progressPercent,
                rank,
                unlockedIds.size(),
                evaluatedNodes.size(),
                List.copyOf(evaluatedNodes));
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
     * Depth-calibrated quadratic XP threshold across 6 rank tiers:
     * Bronze (L1=0, L2=160), Silver (L3=400, L4=720), Gold (L5=1120, L6=1600),
     * Platinum (L7=2160, L8=2800), Diamond (L9=3520, L10=4320), Grand Architect (L11=5200+).
     */
    public static int xpRequiredForLevel(int level) {
        if (level <= 1) {
            return 0;
        }
        int n = level - 1;
        return (40 * n * n) + (120 * n);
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
            List<EvaluatedSkillNode> nodes) {
    }
}

package com.gitupskill.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class XpCalculationAndBossQuestTest {

    private final SkillTreeCatalog catalog = new SkillTreeCatalog();
    private final XpCalculationEngine xpEngine = new XpCalculationEngine(catalog);
    private final BossQuestGenerator questGenerator = new BossQuestGenerator();

    @Test
    void catalogHasValidMultiDomainDagAndSixTierEvolutionRanksMatchLevels() {
        assertThat(catalog.allNodes()).hasSize(31);
        assertThat(catalog.allEdges()).isNotEmpty();

        assertThat(CharacterRank.fromLevel(1)).isEqualTo(CharacterRank.BRONZE);
        assertThat(CharacterRank.fromLevel(2)).isEqualTo(CharacterRank.BRONZE);
        assertThat(CharacterRank.fromLevel(3)).isEqualTo(CharacterRank.SILVER);
        assertThat(CharacterRank.fromLevel(4)).isEqualTo(CharacterRank.SILVER);
        assertThat(CharacterRank.fromLevel(5)).isEqualTo(CharacterRank.GOLD);
        assertThat(CharacterRank.fromLevel(6)).isEqualTo(CharacterRank.GOLD);
        assertThat(CharacterRank.fromLevel(7)).isEqualTo(CharacterRank.PLATINUM);
        assertThat(CharacterRank.fromLevel(8)).isEqualTo(CharacterRank.PLATINUM);
        assertThat(CharacterRank.fromLevel(9)).isEqualTo(CharacterRank.DIAMOND);
        assertThat(CharacterRank.fromLevel(10)).isEqualTo(CharacterRank.DIAMOND);
        assertThat(CharacterRank.fromLevel(11)).isEqualTo(CharacterRank.GRAND_ARCHITECT);
        assertThat(CharacterRank.fromLevel(14)).isEqualTo(CharacterRank.GRAND_ARCHITECT);
    }

    @Test
    void appliesPerRepoDeduplicationDiminishingReturnsAndNodeCap() {
        List<DetectedSkillSignal> signals = List.of(
                new DetectedSkillSignal("java-core", "repo-a", "pom.xml", ArtifactType.POM_XML, 220, 0, "Java 17"),
                new DetectedSkillSignal("java-core", "repo-a", "sub/pom.xml", ArtifactType.POM_XML, 220, 60, "Java 21"),
                new DetectedSkillSignal("java-core", "repo-b", "pom.xml", ArtifactType.POM_XML, 220, 50, "Java 21"),
                new DetectedSkillSignal("java-core", "repo-c", "pom.xml", ArtifactType.POM_XML, 220, 50, "Java 21")
        );

        XpCalculationEngine.XpEvaluationResult result = xpEngine.evaluate(signals);
        EvaluatedSkillNode javaNode = result.nodes().stream()
                .filter(n -> n.id().equals("java-core"))
                .findFirst()
                .orElseThrow();

        // repo-a: 280*1.0=280; repo-b: 270*0.55=149; repo-c: 270*0.30=81 -> capped at maxXp=460!
        assertThat(javaNode.status()).isEqualTo(NodeStatus.UNLOCKED);
        assertThat(javaNode.xp()).isEqualTo(460);
        assertThat(javaNode.masteryLevel()).isEqualTo(5);
        assertThat(javaNode.evidences()).hasSize(3);

        EvaluatedSkillNode springBoot = result.nodes().stream()
                .filter(n -> n.id().equals("spring-boot")).findFirst().orElseThrow();
        EvaluatedSkillNode k8s = result.nodes().stream()
                .filter(n -> n.id().equals("kubernetes")).findFirst().orElseThrow();

        assertThat(springBoot.status()).isEqualTo(NodeStatus.AVAILABLE);
        assertThat(k8s.status()).isEqualTo(NodeStatus.LOCKED);
    }

    @Test
    void transitivelyInfersMissingPrerequisitesSoNoOrphanUnlockedNodesExist() {
        // Only nextjs is signaled directly -> must transitively infer react and typescript
        List<DetectedSkillSignal> signals = List.of(
                new DetectedSkillSignal("nextjs", "web-app", "package.json", ArtifactType.PACKAGE_JSON, 270, 40, "Next.js")
        );

        XpCalculationEngine.XpEvaluationResult result = xpEngine.evaluate(signals);
        Map<String, EvaluatedSkillNode> byId = result.nodes().stream()
                .collect(Collectors.toMap(EvaluatedSkillNode::id, Function.identity()));

        assertThat(byId.get("nextjs").status()).isEqualTo(NodeStatus.UNLOCKED);
        assertThat(byId.get("react").status()).isEqualTo(NodeStatus.UNLOCKED);
        assertThat(byId.get("typescript").status()).isEqualTo(NodeStatus.UNLOCKED);
        // Inferred prerequisites receive lower base XP than direct high-craft evidence
        assertThat(byId.get("react").xp()).isLessThan(byId.get("nextjs").xp());
        assertThat(byId.get("typescript").evidences().getFirst().summary()).contains("Inferred prerequisite");

        // Zero orphan unlocked nodes across the entire DAG
        for (EvaluatedSkillNode node : result.nodes()) {
            if (node.status() == NodeStatus.UNLOCKED) {
                for (String prereq : node.prerequisites()) {
                    assertThat(byId.get(prereq).status())
                            .as("Prerequisite %s of unlocked node %s must also be unlocked", prereq, node.id())
                            .isEqualTo(NodeStatus.UNLOCKED);
                }
            }
        }
    }

    @Test
    void rewardsFocusedSingleStackDepthOverShallowBreadth() {
        // Focused Java/Spring Backend Specialist (7 nodes deeply mastered across 3 quality repos)
        List<String> specialistSkills = List.of(
                "java-core", "spring-boot", "api-security", "postgresql",
                "docker", "github-actions", "automated-testing"
        );
        List<DetectedSkillSignal> deepSignals = specialistSkills.stream()
                .flatMap(id -> List.of(
                        new DetectedSkillSignal(id, "prod-1", "pom.xml", ArtifactType.POM_XML, 310, 95, "Deep prod 1"),
                        new DetectedSkillSignal(id, "prod-2", "pom.xml", ArtifactType.POM_XML, 300, 80, "Deep prod 2"),
                        new DetectedSkillSignal(id, "prod-3", "pom.xml", ArtifactType.POM_XML, 280, 70, "Deep prod 3")
                ).stream())
                .toList();

        XpCalculationEngine.XpEvaluationResult specialistResult = xpEngine.evaluate(deepSignals);
        assertThat(specialistResult.unlockedNodesCount()).isEqualTo(7);
        assertThat(specialistResult.characterRank()).isEqualTo(CharacterRank.GRAND_ARCHITECT);
        assertThat(specialistResult.level()).isGreaterThanOrEqualTo(11);

        // Shallow breadth farmer (12 low-mastery forked nodes, ~75 XP each -> no depth or track mastery bonuses)
        List<String> shallowSkills = List.of(
                "java-core", "nodejs-backend", "python-core", "go-backend",
                "dotnet-backend", "typescript", "tailwind-css", "postgresql",
                "mongodb", "redis", "docker", "github-actions"
        );
        List<DetectedSkillSignal> shallowSignals = shallowSkills.stream()
                .map(id -> new DetectedSkillSignal(id, "fork-repo", "manifest", ArtifactType.REPO_METADATA, 65, 10, "Fork 0.25x"))
                .toList();

        XpCalculationEngine.XpEvaluationResult shallowResult = xpEngine.evaluate(shallowSignals);
        assertThat(shallowResult.unlockedNodesCount()).isEqualTo(12);
        assertThat(shallowResult.totalXp()).isLessThan(specialistResult.totalXp() / 3);
        assertThat(shallowResult.characterRank()).isIn(CharacterRank.SILVER, CharacterRank.GOLD);
    }

    @Test
    void bossQuestGeneratorPrioritizesAvailableFrontierNodesAndExcludesUnlocked() {
        List<DetectedSkillSignal> signals = List.of(
                new DetectedSkillSignal("docker", "app", "Dockerfile", ArtifactType.DOCKERFILE, 220, 80, "Multi-stage Docker"),
                new DetectedSkillSignal("java-core", "app", "pom.xml", ArtifactType.POM_XML, 220, 60, "Java 21"),
                new DetectedSkillSignal("spring-boot", "app", "pom.xml", ArtifactType.POM_XML, 270, 50, "Spring Boot")
        );

        XpCalculationEngine.XpEvaluationResult eval = xpEngine.evaluate(signals);
        List<BossQuest> quests = questGenerator.generateQuests(eval.nodes(), 5);

        assertThat(quests).hasSize(5);
        assertThat(quests).noneMatch(q -> q.targetSkillId().equals("docker")
                || q.targetSkillId().equals("java-core")
                || q.targetSkillId().equals("spring-boot"));
        assertThat(quests).allMatch(BossQuest::prerequisitesMet);
        assertThat(quests).allSatisfy(q -> {
            assertThat(q.bossTitle()).isNotBlank();
            assertThat(q.deliverableArtifact()).isNotBlank();
            assertThat(q.acceptanceCriteria()).isNotEmpty();
        });
    }
}

package com.techtree.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class XpCalculationAndBossQuestTest {

    private final SkillTreeCatalog catalog = new SkillTreeCatalog();
    private final XpCalculationEngine xpEngine = new XpCalculationEngine(catalog);
    private final BossQuestGenerator questGenerator = new BossQuestGenerator();

    @Test
    void catalogHasValidDagAndSixTierEvolutionRanksMatchLevels() {
        assertThat(catalog.allNodes()).hasSize(18);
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
        // Two pom.xml files in the SAME repo should keep only the strongest signal (anti-farming)
        List<DetectedSkillSignal> signals = List.of(
                new DetectedSkillSignal("java-core", "repo-a", "pom.xml", ArtifactType.POM_XML, 200, 0, "Java 17"),
                new DetectedSkillSignal("java-core", "repo-a", "sub/pom.xml", ArtifactType.POM_XML, 200, 60, "Java 21"),
                new DetectedSkillSignal("java-core", "repo-b", "pom.xml", ArtifactType.POM_XML, 200, 40, "Java 21"),
                new DetectedSkillSignal("java-core", "repo-c", "pom.xml", ArtifactType.POM_XML, 200, 40, "Java 21")
        );

        XpCalculationEngine.XpEvaluationResult result = xpEngine.evaluate(signals);
        EvaluatedSkillNode javaNode = result.nodes().stream()
                .filter(n -> n.id().equals("java-core"))
                .findFirst()
                .orElseThrow();

        // repo-a: 260 * 1.0 = 260; repo-b: 240 * 0.5 = 120; repo-c: 240 * 0.25 = 60 -> capped at maxXp=400!
        assertThat(javaNode.status()).isEqualTo(NodeStatus.UNLOCKED);
        assertThat(javaNode.xp()).isEqualTo(400);
        assertThat(javaNode.masteryLevel()).isEqualTo(5);
        assertThat(javaNode.evidences()).hasSize(3);

        // spring-boot depends on java-core -> should now be AVAILABLE; spring-security -> LOCKED
        EvaluatedSkillNode springBoot = result.nodes().stream()
                .filter(n -> n.id().equals("spring-boot")).findFirst().orElseThrow();
        EvaluatedSkillNode springSec = result.nodes().stream()
                .filter(n -> n.id().equals("spring-security")).findFirst().orElseThrow();

        assertThat(springBoot.status()).isEqualTo(NodeStatus.AVAILABLE);
        assertThat(springSec.status()).isEqualTo(NodeStatus.LOCKED);
    }

    @Test
    void bossQuestGeneratorPrioritizesAvailableFrontierNodesAndExcludesUnlocked() {
        List<DetectedSkillSignal> signals = List.of(
                new DetectedSkillSignal("docker", "app", "Dockerfile", ArtifactType.DOCKERFILE, 220, 80, "Multi-stage Docker"),
                new DetectedSkillSignal("java-core", "app", "pom.xml", ArtifactType.POM_XML, 200, 60, "Java 21"),
                new DetectedSkillSignal("spring-boot", "app", "pom.xml", ArtifactType.POM_XML, 250, 50, "Spring Boot")
        );

        XpCalculationEngine.XpEvaluationResult eval = xpEngine.evaluate(signals);
        List<BossQuest> quests = questGenerator.generateQuests(eval.nodes(), 5);

        assertThat(quests).hasSize(5);
        assertThat(quests).noneMatch(q -> q.targetSkillId().equals("docker")
                || q.targetSkillId().equals("java-core")
                || q.targetSkillId().equals("spring-boot"));
        // All top 5 quests must have prerequisitesMet=true since multiple AVAILABLE nodes exist
        assertThat(quests).allMatch(BossQuest::prerequisitesMet);
        assertThat(quests).allSatisfy(q -> {
            assertThat(q.bossTitle()).isNotBlank();
            assertThat(q.deliverableArtifact()).isNotBlank();
            assertThat(q.acceptanceCriteria()).isNotEmpty();
        });
    }
}

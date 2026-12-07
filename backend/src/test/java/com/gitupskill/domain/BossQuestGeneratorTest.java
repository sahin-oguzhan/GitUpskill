package com.gitupskill.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class BossQuestGeneratorTest {

    private final SkillTreeCatalog catalog = new SkillTreeCatalog();
    private final XpCalculationEngine xpEngine = new XpCalculationEngine(catalog);
    private final BossQuestGenerator generator = new BossQuestGenerator();

    @Test
    void generateAllQuests_returnsEveryNonUnlockedNodeWithDedicatedBlueprint() {
        XpCalculationEngine.XpEvaluationResult evaluation = xpEngine.evaluate(List.of(
                signal("java-core", 320),
                signal("spring-boot", 360)));

        List<BossQuest> quests = generator.generateAllQuests(evaluation.nodes());

        int totalNodes = catalog.allNodes().size();
        assertThat(totalNodes).isEqualTo(31);
        assertThat(quests).hasSize(totalNodes - 2);
        assertThat(quests)
                .extracting(BossQuest::targetSkillId)
                .doesNotContain("java-core", "spring-boot");
        assertThat(quests)
                .allSatisfy(quest -> {
                    assertThat(quest.deliverableArtifact()).isNotEqualTo("README.md");
                    assertThat(quest.acceptanceCriteria()).hasSizeGreaterThanOrEqualTo(3);
                });
    }

    @Test
    void javaSpringUser_prioritizesActiveBackendContinuationsAndComplementaryInfraBeforeRustOrGo() {
        XpCalculationEngine.XpEvaluationResult evaluation = xpEngine.evaluate(List.of(
                signal("java-core", 320),
                signal("spring-boot", 360)));

        List<BossQuest> quests = generator.generateAllQuests(evaluation.nodes());
        List<String> orderedIds = quests.stream().map(BossQuest::targetSkillId).toList();

        // Bucket 0: active category (BACKEND) continuation quests with prerequisites met
        int apiSecurityIdx = orderedIds.indexOf("api-security");
        int graphqlIdx = orderedIds.indexOf("graphql-grpc");

        // Bucket 1: complementary engineering layers (Docker, CI/CD, SQL/Data, Cloud IaC)
        int dockerIdx = orderedIds.indexOf("docker");
        int githubActionsIdx = orderedIds.indexOf("github-actions");
        int postgresqlIdx = orderedIds.indexOf("postgresql");

        // Bucket 2: alternative language roots
        int rustIdx = orderedIds.indexOf("rust-systems");
        int goIdx = orderedIds.indexOf("go-backend");

        // Bucket 3/4: locked quests (e.g. kubernetes requires docker)
        int kubernetesIdx = orderedIds.indexOf("kubernetes");

        assertThat(apiSecurityIdx).isGreaterThanOrEqualTo(0);
        assertThat(graphqlIdx).isGreaterThanOrEqualTo(0);
        assertThat(dockerIdx).isGreaterThan(apiSecurityIdx);
        assertThat(dockerIdx).isGreaterThan(graphqlIdx);

        assertThat(dockerIdx).isLessThan(rustIdx);
        assertThat(githubActionsIdx).isLessThan(rustIdx);
        assertThat(postgresqlIdx).isLessThan(goIdx);

        assertThat(rustIdx).isLessThan(kubernetesIdx);
        assertThat(goIdx).isLessThan(kubernetesIdx);
    }

    @Test
    void reactUser_prioritizesNextjsAndTailwindBeforeAlternativeBackendLanguages() {
        XpCalculationEngine.XpEvaluationResult evaluation = xpEngine.evaluate(List.of(
                signal("typescript", 300),
                signal("react", 340)));

        List<BossQuest> quests = generator.generateAllQuests(evaluation.nodes());
        List<String> orderedIds = quests.stream().map(BossQuest::targetSkillId).toList();

        int nextjsIdx = orderedIds.indexOf("nextjs");
        int tailwindIdx = orderedIds.indexOf("tailwind-css");
        int stateLayerIdx = orderedIds.indexOf("state-data-layer");
        int dockerIdx = orderedIds.indexOf("docker");
        int rustIdx = orderedIds.indexOf("rust-systems");
        int goIdx = orderedIds.indexOf("go-backend");

        // Active frontend continuations come first (Bucket 0)
        assertThat(nextjsIdx).isLessThan(dockerIdx);
        assertThat(tailwindIdx).isLessThan(dockerIdx);
        assertThat(stateLayerIdx).isLessThan(dockerIdx);

        // Complementary infra (Bucket 1) precedes alternative backend roots (Bucket 2)
        assertThat(dockerIdx).isLessThan(rustIdx);
        assertThat(dockerIdx).isLessThan(goIdx);
    }

    @Test
    void everyCatalogNodeHasNonFallbackBlueprintWhenZeroNodesUnlocked() {
        XpCalculationEngine.XpEvaluationResult evaluation = xpEngine.evaluate(List.of());
        List<BossQuest> quests = generator.generateAllQuests(evaluation.nodes());

        Set<String> catalogIds = catalog.allNodes().stream()
                .map(SkillNodeDefinition::id)
                .collect(Collectors.toSet());
        Set<String> questIds = quests.stream()
                .map(BossQuest::targetSkillId)
                .collect(Collectors.toSet());

        assertThat(questIds).containsExactlyInAnyOrderElementsOf(catalogIds);
        assertThat(quests)
                .extracting(BossQuest::deliverableArtifact)
                .doesNotContain("README.md");
    }

    private DetectedSkillSignal signal(String skillId, int points) {
        return new DetectedSkillSignal(
                skillId,
                "demo-repo",
                "pom.xml",
                ArtifactType.POM_XML,
                points,
                0,
                "Verified signal for " + skillId);
    }
}

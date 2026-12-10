package com.gitupskill.persistence.mongo;

import com.gitupskill.domain.BossQuest;
import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.EvaluatedSkillNode;
import com.gitupskill.domain.SkillEdge;
import com.gitupskill.domain.GitUpskillSnapshot;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "tech_tree_snapshots")
public class GitUpskillSnapshotDocument {

    @Id
    private String id;

    @Indexed
    private String canonicalUsername;

    private String githubUsername;
    private Instant scannedAt;
    private int totalXp;
    private int level;
    private int currentLevelFloorXp;
    private int nextLevelXp;
    private int progressPercent;
    private CharacterRank characterRank;
    private int unlockedNodesCount;
    private int totalNodesCount;
    private List<String> scannedRepositories;
    private List<EvaluatedSkillNode> nodes;
    private List<SkillEdge> edges;
    private List<BossQuest> bossQuests;
    private int breadthScore;
    private int depthScore;
    private int breadthXp;
    private int depthXp;
    private int impactXp;
    private int publicReposCount;
    private long totalStars;
    private int accountAgeYears;

    public GitUpskillSnapshotDocument() {
    }

    public static GitUpskillSnapshotDocument fromDomain(GitUpskillSnapshot snapshot) {
        GitUpskillSnapshotDocument doc = new GitUpskillSnapshotDocument();
        doc.id = snapshot.snapshotId();
        doc.canonicalUsername = snapshot.canonicalUsername();
        doc.githubUsername = snapshot.githubUsername();
        doc.scannedAt = snapshot.scannedAt();
        doc.totalXp = snapshot.totalXp();
        doc.level = snapshot.level();
        doc.currentLevelFloorXp = snapshot.currentLevelFloorXp();
        doc.nextLevelXp = snapshot.nextLevelXp();
        doc.progressPercent = snapshot.progressPercent();
        doc.characterRank = snapshot.characterRank();
        doc.unlockedNodesCount = snapshot.unlockedNodesCount();
        doc.totalNodesCount = snapshot.totalNodesCount();
        doc.scannedRepositories = snapshot.scannedRepositories();
        doc.nodes = snapshot.nodes();
        doc.edges = snapshot.edges();
        doc.bossQuests = snapshot.bossQuests();
        doc.breadthScore = snapshot.breadthScore();
        doc.depthScore = snapshot.depthScore();
        doc.breadthXp = snapshot.breadthXp();
        doc.depthXp = snapshot.depthXp();
        doc.impactXp = snapshot.impactXp();
        doc.publicReposCount = snapshot.publicReposCount();
        doc.totalStars = snapshot.totalStars();
        doc.accountAgeYears = snapshot.accountAgeYears();
        return doc;
    }

    public GitUpskillSnapshot toDomain() {
        List<String> repos = scannedRepositories != null ? scannedRepositories : List.of();
        return new GitUpskillSnapshot(
                id,
                githubUsername,
                canonicalUsername,
                scannedAt,
                totalXp,
                level,
                currentLevelFloorXp,
                nextLevelXp,
                progressPercent,
                characterRank,
                unlockedNodesCount,
                totalNodesCount,
                repos,
                nodes != null ? nodes : List.of(),
                edges != null ? edges : List.of(),
                bossQuests != null ? bossQuests : List.of(),
                breadthScore,
                depthScore,
                breadthXp,
                depthXp,
                impactXp,
                publicReposCount > 0 ? publicReposCount : repos.size(),
                totalStars,
                accountAgeYears);
    }

    public String getId() {
        return id;
    }

    public String getCanonicalUsername() {
        return canonicalUsername;
    }

    public Instant getScannedAt() {
        return scannedAt;
    }
}

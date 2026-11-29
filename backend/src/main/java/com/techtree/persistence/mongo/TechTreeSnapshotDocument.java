package com.techtree.persistence.mongo;

import com.techtree.domain.BossQuest;
import com.techtree.domain.CharacterRank;
import com.techtree.domain.EvaluatedSkillNode;
import com.techtree.domain.SkillEdge;
import com.techtree.domain.TechTreeSnapshot;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "tech_tree_snapshots")
public class TechTreeSnapshotDocument {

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

    public TechTreeSnapshotDocument() {
    }

    public static TechTreeSnapshotDocument fromDomain(TechTreeSnapshot snapshot) {
        TechTreeSnapshotDocument doc = new TechTreeSnapshotDocument();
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
        return doc;
    }

    public TechTreeSnapshot toDomain() {
        return new TechTreeSnapshot(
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
                scannedRepositories != null ? scannedRepositories : List.of(),
                nodes != null ? nodes : List.of(),
                edges != null ? edges : List.of(),
                bossQuests != null ? bossQuests : List.of());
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

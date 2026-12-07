package com.gitupskill.scan.api;

import com.gitupskill.domain.CharacterRank;
import com.gitupskill.domain.SkillEdge;
import com.gitupskill.domain.SkillNodeDefinition;

import java.util.Arrays;
import java.util.List;

public record GitUpskillCatalogResponse(
        List<SkillNodeDefinition> nodes,
        List<SkillEdge> edges,
        List<GitUpskillSnapshotResponse.RankView> ranks) {

    public static GitUpskillCatalogResponse of(List<SkillNodeDefinition> nodes, List<SkillEdge> edges) {
        List<GitUpskillSnapshotResponse.RankView> rankViews = Arrays.stream(CharacterRank.values())
                .map(r -> new GitUpskillSnapshotResponse.RankView(
                        r.name(), r.displayTitleTr(), r.displayTitleEn(), r.minLevel()))
                .toList();
        return new GitUpskillCatalogResponse(nodes, edges, rankViews);
    }
}

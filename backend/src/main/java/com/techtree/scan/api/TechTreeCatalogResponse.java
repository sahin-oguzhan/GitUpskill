package com.techtree.scan.api;

import com.techtree.domain.CharacterRank;
import com.techtree.domain.SkillEdge;
import com.techtree.domain.SkillNodeDefinition;

import java.util.Arrays;
import java.util.List;

public record TechTreeCatalogResponse(
        List<SkillNodeDefinition> nodes,
        List<SkillEdge> edges,
        List<TechTreeSnapshotResponse.RankView> ranks) {

    public static TechTreeCatalogResponse of(List<SkillNodeDefinition> nodes, List<SkillEdge> edges) {
        List<TechTreeSnapshotResponse.RankView> rankViews = Arrays.stream(CharacterRank.values())
                .map(r -> new TechTreeSnapshotResponse.RankView(
                        r.name(), r.displayTitleTr(), r.displayTitleEn(), r.minLevel()))
                .toList();
        return new TechTreeCatalogResponse(nodes, edges, rankViews);
    }
}

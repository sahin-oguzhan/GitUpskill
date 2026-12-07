import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  computeDeveloperComparison,
  computeScanDelta,
} from "./compare-and-delta.ts";
import type {
  EvaluatedSkillNode,
  SkillCategory,
  GitUpskillSnapshotResponse,
} from "./gitupskill-types.ts";

function makeNode(
  id: string,
  name: string,
  category: SkillCategory,
  status: "UNLOCKED" | "AVAILABLE" | "LOCKED",
  xp: number
): EvaluatedSkillNode {
  return {
    id,
    name,
    category,
    tier: 1,
    status,
    xp,
    maxXp: 500,
    masteryLevel: status === "UNLOCKED" ? 4 : 0,
    prerequisites: [],
    summary: name,
    evidences: [],
  };
}

function makeSnapshot(
  username: string,
  snapshotId: string,
  totalXp: number,
  level: number,
  rankCode: "GOLD" | "PLATINUM",
  nodes: EvaluatedSkillNode[]
): GitUpskillSnapshotResponse {
  return {
    snapshotId,
    githubUsername: username,
    canonicalUsername: username.toLowerCase(),
    scannedAt: "2026-12-03T18:00:00Z",
    totalXp,
    level,
    currentLevelFloorXp: 1600,
    nextLevelXp: 2800,
    progressPercent: 50,
    characterRank: {
      code: rankCode,
      titleTr: rankCode === "PLATINUM" ? "Platinum" : "Gold",
      titleEn: rankCode === "PLATINUM" ? "Platinum" : "Gold",
      minLevel: rankCode === "PLATINUM" ? 7 : 5,
    },
    unlockedNodesCount: nodes.filter((n) => n.status === "UNLOCKED").length,
    totalNodesCount: nodes.length,
    scannedRepositories: ["repo-1", "repo-2"],
    nodes,
    edges: [],
    bossQuests: [],
  };
}

describe("computeDeveloperComparison", () => {
  it("computes XP/level diffs, category leaders and skill set intersections", () => {
    const left = makeSnapshot("Alice", "s1", 3200, 8, "PLATINUM", [
      makeNode("java-core", "Java", "BACKEND", "UNLOCKED", 400),
      makeNode("spring-boot", "Spring Boot", "BACKEND", "UNLOCKED", 450),
      makeNode("react", "React", "FRONTEND", "UNLOCKED", 320),
      makeNode("docker", "Docker", "CONTAINERS_ORCHESTRATION", "LOCKED", 0),
    ]);

    const right = makeSnapshot("Bob", "s2", 1960, 6, "GOLD", [
      makeNode("java-core", "Java", "BACKEND", "UNLOCKED", 350),
      makeNode("spring-boot", "Spring Boot", "BACKEND", "LOCKED", 0),
      makeNode("react", "React", "FRONTEND", "UNLOCKED", 460),
      makeNode("docker", "Docker", "CONTAINERS_ORCHESTRATION", "UNLOCKED", 380),
    ]);

    const result = computeDeveloperComparison(left, right);

    assert.equal(result.xpDiff, 1240);
    assert.equal(result.levelDiff, 2);
    assert.equal(result.unlockedDiff, 0);

    assert.deepEqual(
      result.sharedSkills.map((s) => s.id),
      ["react", "java-core"]
    );
    assert.deepEqual(
      result.onlyLeftSkills.map((s) => s.id),
      ["spring-boot"]
    );
    assert.deepEqual(
      result.onlyRightSkills.map((s) => s.id),
      ["docker"]
    );

    const backend = result.categories.find((c) => c.category === "BACKEND");
    assert.equal(backend?.leader, "left");
    assert.equal(backend?.leftXp, 850);
    assert.equal(backend?.rightXp, 350);

    const frontend = result.categories.find((c) => c.category === "FRONTEND");
    assert.equal(frontend?.leader, "right");

    const containers = result.categories.find(
      (c) => c.category === "CONTAINERS_ORCHESTRATION"
    );
    assert.equal(containers?.leader, "right");
  });
});

describe("computeScanDelta", () => {
  it("computes gained XP, rank evolution and newly unlocked skills", () => {
    const prev = makeSnapshot("Alice", "snap-1", 2050, 6, "GOLD", [
      makeNode("java-core", "Java", "BACKEND", "UNLOCKED", 350),
      makeNode("docker", "Docker", "CONTAINERS_ORCHESTRATION", "AVAILABLE", 0),
      makeNode("kubernetes", "Kubernetes", "CONTAINERS_ORCHESTRATION", "LOCKED", 0),
    ]);

    const curr = makeSnapshot("Alice", "snap-2", 2920, 8, "PLATINUM", [
      makeNode("java-core", "Java", "BACKEND", "UNLOCKED", 420),
      makeNode("docker", "Docker", "CONTAINERS_ORCHESTRATION", "UNLOCKED", 390),
      makeNode("kubernetes", "Kubernetes", "CONTAINERS_ORCHESTRATION", "UNLOCKED", 480),
    ]);

    const delta = computeScanDelta(prev, curr);
    assert.ok(delta);
    assert.equal(delta.xpGained, 870);
    assert.equal(delta.levelDelta, 2);
    assert.equal(delta.rankChanged, true);
    assert.equal(delta.previousRank.code, "GOLD");
    assert.equal(delta.currentRank.code, "PLATINUM");
    assert.equal(delta.hasChanges, true);
    assert.deepEqual(
      delta.newlyUnlockedNodes.map((n) => n.id),
      ["kubernetes", "docker"]
    );
  });

  it("returns null for different users or identical snapshot IDs", () => {
    const prev = makeSnapshot("Alice", "snap-1", 2050, 6, "GOLD", []);
    const other = makeSnapshot("Bob", "snap-2", 2500, 7, "PLATINUM", []);
    assert.equal(computeScanDelta(prev, other), null);
    assert.equal(computeScanDelta(prev, prev), null);
  });
});

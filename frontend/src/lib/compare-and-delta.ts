import type {
  CharacterRankView,
  EvaluatedSkillNode,
  SkillCategory,
  GitUpskillSnapshotResponse,
} from "./gitupskill-types";

export const CATEGORY_COMPARE_META: {
  category: SkillCategory;
  labelTr: string;
  labelEn: string;
}[] = [
  { category: "BACKEND", labelTr: "Backend & API", labelEn: "Backend & API" },
  { category: "FRONTEND", labelTr: "Frontend & Mobile", labelEn: "Frontend & Mobile" },
  { category: "DATA_MESSAGING", labelTr: "Veri & Mesajlaşma", labelEn: "Data & Streaming" },
  { category: "CONTAINERS_ORCHESTRATION", labelTr: "Konteyner & Orkestrasyon", labelEn: "Containers & K8s" },
  { category: "CLOUD_IAC", labelTr: "Bulut & IaC", labelEn: "Cloud & IaC" },
  { category: "CICD_QUALITY", labelTr: "CI/CD & Test", labelEn: "CI/CD & Quality" },
];

export interface CategoryComparison {
  category: SkillCategory;
  labelTr: string;
  labelEn: string;
  leftXp: number;
  rightXp: number;
  leftUnlocked: number;
  rightUnlocked: number;
  totalInCategory: number;
  leader: "left" | "right" | "tie";
}

export interface SharedSkillComparison {
  id: string;
  name: string;
  category: SkillCategory;
  leftXp: number;
  rightXp: number;
}

export interface DeveloperComparison {
  xpDiff: number;
  levelDiff: number;
  unlockedDiff: number;
  categories: CategoryComparison[];
  sharedSkills: SharedSkillComparison[];
  onlyLeftSkills: EvaluatedSkillNode[];
  onlyRightSkills: EvaluatedSkillNode[];
}

export interface ScanDeltaSummary {
  canonicalUsername: string;
  githubUsername: string;
  xpGained: number;
  previousLevel: number;
  currentLevel: number;
  levelDelta: number;
  rankChanged: boolean;
  previousRank: CharacterRankView;
  currentRank: CharacterRankView;
  newlyUnlockedNodes: EvaluatedSkillNode[];
  hasChanges: boolean;
}

export function computeDeveloperComparison(
  left: GitUpskillSnapshotResponse,
  right: GitUpskillSnapshotResponse
): DeveloperComparison {
  const leftUnlockedMap = new Map<string, EvaluatedSkillNode>();
  for (const node of left.nodes) {
    if (node.status === "UNLOCKED") {
      leftUnlockedMap.set(node.id, node);
    }
  }

  const rightUnlockedMap = new Map<string, EvaluatedSkillNode>();
  for (const node of right.nodes) {
    if (node.status === "UNLOCKED") {
      rightUnlockedMap.set(node.id, node);
    }
  }

  const sharedSkills: SharedSkillComparison[] = [];
  const onlyLeftSkills: EvaluatedSkillNode[] = [];
  const onlyRightSkills: EvaluatedSkillNode[] = [];

  for (const [id, leftNode] of leftUnlockedMap.entries()) {
    const rightNode = rightUnlockedMap.get(id);
    if (rightNode) {
      sharedSkills.push({
        id,
        name: leftNode.name,
        category: leftNode.category,
        leftXp: leftNode.xp,
        rightXp: rightNode.xp,
      });
    } else {
      onlyLeftSkills.push(leftNode);
    }
  }

  for (const [id, rightNode] of rightUnlockedMap.entries()) {
    if (!leftUnlockedMap.has(id)) {
      onlyRightSkills.push(rightNode);
    }
  }

  sharedSkills.sort((a, b) => b.leftXp + b.rightXp - (a.leftXp + a.rightXp));
  onlyLeftSkills.sort((a, b) => b.xp - a.xp);
  onlyRightSkills.sort((a, b) => b.xp - a.xp);

  const categories: CategoryComparison[] = CATEGORY_COMPARE_META.map(
    ({ category, labelTr, labelEn }) => {
      const leftNodes = left.nodes.filter((n) => n.category === category);
      const rightNodes = right.nodes.filter((n) => n.category === category);

      const leftXp = leftNodes
        .filter((n) => n.status === "UNLOCKED")
        .reduce((sum, n) => sum + n.xp, 0);
      const rightXp = rightNodes
        .filter((n) => n.status === "UNLOCKED")
        .reduce((sum, n) => sum + n.xp, 0);

      const leftUnlocked = leftNodes.filter((n) => n.status === "UNLOCKED").length;
      const rightUnlocked = rightNodes.filter((n) => n.status === "UNLOCKED").length;
      const totalInCategory = Math.max(leftNodes.length, rightNodes.length);

      let leader: "left" | "right" | "tie" = "tie";
      if (leftXp > rightXp) {
        leader = "left";
      } else if (rightXp > leftXp) {
        leader = "right";
      } else if (leftUnlocked > rightUnlocked) {
        leader = "left";
      } else if (rightUnlocked > leftUnlocked) {
        leader = "right";
      }

      return {
        category,
        labelTr,
        labelEn,
        leftXp,
        rightXp,
        leftUnlocked,
        rightUnlocked,
        totalInCategory,
        leader,
      };
    }
  );

  return {
    xpDiff: left.totalXp - right.totalXp,
    levelDiff: left.level - right.level,
    unlockedDiff: left.unlockedNodesCount - right.unlockedNodesCount,
    categories,
    sharedSkills,
    onlyLeftSkills,
    onlyRightSkills,
  };
}

export function computeScanDelta(
  previous: GitUpskillSnapshotResponse | null,
  current: GitUpskillSnapshotResponse
): ScanDeltaSummary | null {
  if (!previous) return null;
  if (previous.canonicalUsername !== current.canonicalUsername) return null;
  if (previous.snapshotId === current.snapshotId) return null;

  const prevUnlockedIds = new Set(
    previous.nodes.filter((n) => n.status === "UNLOCKED").map((n) => n.id)
  );

  const newlyUnlockedNodes = current.nodes
    .filter((n) => n.status === "UNLOCKED" && !prevUnlockedIds.has(n.id))
    .sort((a, b) => b.xp - a.xp);

  const xpGained = current.totalXp - previous.totalXp;
  const levelDelta = current.level - previous.level;
  const rankChanged =
    previous.characterRank.code !== current.characterRank.code;

  return {
    canonicalUsername: current.canonicalUsername,
    githubUsername: current.githubUsername,
    xpGained,
    previousLevel: previous.level,
    currentLevel: current.level,
    levelDelta,
    rankChanged,
    previousRank: previous.characterRank,
    currentRank: current.characterRank,
    newlyUnlockedNodes,
    hasChanges:
      xpGained !== 0 ||
      levelDelta !== 0 ||
      rankChanged ||
      newlyUnlockedNodes.length > 0,
  };
}

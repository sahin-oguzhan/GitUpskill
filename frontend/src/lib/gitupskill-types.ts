export type SkillCategory =
  | "BACKEND"
  | "FRONTEND"
  | "DATA_MESSAGING"
  | "CONTAINERS_ORCHESTRATION"
  | "CLOUD_IAC"
  | "CICD_QUALITY";

export type ArtifactType =
  | "POM_XML"
  | "GRADLE_BUILD"
  | "PACKAGE_JSON"
  | "PYTHON_MANIFEST"
  | "GO_MOD"
  | "DOTNET_CSPROJ"
  | "RUST_CARGO"
  | "FLUTTER_PUBSPEC"
  | "DOCKERFILE"
  | "KUBERNETES_MANIFEST"
  | "GITHUB_WORKFLOW"
  | "GITLAB_CI"
  | "TERRAFORM"
  | "REPO_METADATA";

export type NodeStatus = "UNLOCKED" | "AVAILABLE" | "LOCKED";

export type CharacterRankCode =
  | "BRONZE"
  | "SILVER"
  | "GOLD"
  | "PLATINUM"
  | "DIAMOND"
  | "GRAND_ARCHITECT";

export type BossQuestDifficulty = "NORMAL" | "EPIC" | "LEGENDARY";

export interface CharacterRankView {
  code: CharacterRankCode;
  titleTr: string;
  titleEn: string;
  minLevel: number;
}

export interface SkillEvidence {
  repositoryName: string;
  filePath: string;
  artifactType: ArtifactType;
  xpAwarded: number;
  summary: string;
}

export interface EvaluatedSkillNode {
  id: string;
  name: string;
  category: SkillCategory;
  tier: number;
  status: NodeStatus;
  xp: number;
  maxXp: number;
  masteryLevel: number;
  prerequisites: string[];
  summary: string;
  evidences: SkillEvidence[];
}

export interface SkillEdge {
  fromNodeId: string;
  toNodeId: string;
}

export interface BossQuest {
  questId: string;
  targetSkillId: string;
  targetSkillName: string;
  bossTitle: string;
  difficulty: BossQuestDifficulty;
  xpReward: number;
  brief: string;
  deliverableArtifact: string;
  acceptanceCriteria: string[];
  prerequisitesMet: boolean;
}

export interface GitUpskillSnapshotResponse {
  snapshotId: string;
  githubUsername: string;
  canonicalUsername: string;
  scannedAt: string;
  totalXp: number;
  level: number;
  currentLevelFloorXp: number;
  nextLevelXp: number;
  progressPercent: number;
  characterRank: CharacterRankView;
  unlockedNodesCount: number;
  totalNodesCount: number;
  scannedRepositories: string[];
  nodes: EvaluatedSkillNode[];
  edges: SkillEdge[];
  bossQuests: BossQuest[];
  breadthScore?: number;
  depthScore?: number;
  breadthXp?: number;
  depthXp?: number;
  impactXp?: number;
  publicReposCount?: number;
  totalStars?: number;
  accountAgeYears?: number;
}

export interface ActivityEntry {
  eventId: string;
  eventType: "SCAN_COMPLETED" | "USER_LEVELED_UP" | "CARD_ASSET_READY";
  canonicalUsername: string;
  summary: string;
  occurredAt: string;
}

export interface ActivityFeedResponse {
  githubUsername: string;
  canonicalUsername: string;
  entries: ActivityEntry[];
}

export interface PresignCardUploadRequest {
  githubUsername: string;
  snapshotId: string;
  contentType: "image/png" | "image/svg+xml";
  contentLengthBytes: number;
}

export interface PresignedUrlResponse {
  objectKey: string;
  method: "PUT" | "GET";
  url: string;
  expiresAt: string;
  requiredHeaders: Record<string, string>;
}

export interface LeaderboardEntry {
  rankPosition: number;
  githubUsername: string;
  canonicalUsername: string;
  totalXp: number;
  level: number;
  characterRank: CharacterRankView;
  unlockedNodesCount: number;
  totalNodesCount: number;
  scannedReposCount: number;
  lastScannedAt: string;
  breadthScore?: number;
  depthScore?: number;
  publicReposCount?: number;
  totalStars?: number;
}

export interface LeaderboardResponse {
  entries: LeaderboardEntry[];
  totalCount: number;
  page: number;
  size: number;
  hasNext: boolean;
  myEntry: LeaderboardEntry | null;
}


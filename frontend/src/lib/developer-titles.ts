import type { CharacterRankCode, GitUpskillSnapshotResponse } from "./gitupskill-types";

export type TitleCategory = "rank" | "achievement";

export interface DeveloperTitleOption {
  id: string;
  label: string;
  category: TitleCategory;
  requirementTr: string;
  requirementEn: string;
  unlocked: boolean;
}

const RANK_ORDER: Record<CharacterRankCode, number> = {
  BRONZE: 1,
  SILVER: 2,
  GOLD: 3,
  PLATINUM: 4,
  DIAMOND: 5,
  GRAND_ARCHITECT: 6,
};

interface TitleDefinition {
  id: string;
  label: string;
  category: TitleCategory;
  requirementTr: string;
  requirementEn: string;
  isUnlocked: (ctx: {
    rankOrder: number;
    unlockedIds: Set<string>;
    unlockedCount: number;
  }) => boolean;
}

const TITLE_CATALOG: TitleDefinition[] = [
  // Rank Progression Titles
  {
    id: "silicon-initiate",
    label: "Silicon Initiate",
    category: "rank",
    requirementTr: "Bronze rütbesi (Seviye 1+)",
    requirementEn: "Bronze tier (Level 1+)",
    isUnlocked: ({ rankOrder }) => rankOrder >= 1,
  },
  {
    id: "systems-crafter",
    label: "Systems Crafter",
    category: "rank",
    requirementTr: "Silver rütbesi (Seviye 3+)",
    requirementEn: "Silver tier (Level 3+)",
    isUnlocked: ({ rankOrder }) => rankOrder >= 2,
  },
  {
    id: "fullstack-forger",
    label: "Full-Stack Forger",
    category: "rank",
    requirementTr: "Gold rütbesi (Seviye 5+)",
    requirementEn: "Gold tier (Level 5+)",
    isUnlocked: ({ rankOrder }) => rankOrder >= 3,
  },
  {
    id: "distributed-sentinel",
    label: "Distributed Sentinel",
    category: "rank",
    requirementTr: "Platinum rütbesi (Seviye 7+)",
    requirementEn: "Platinum tier (Level 7+)",
    isUnlocked: ({ rankOrder }) => rankOrder >= 4,
  },
  {
    id: "cloud-core-architect",
    label: "Cloud Core Architect",
    category: "rank",
    requirementTr: "Diamond rütbesi (Seviye 9+)",
    requirementEn: "Diamond tier (Level 9+)",
    isUnlocked: ({ rankOrder }) => rankOrder >= 5,
  },
  {
    id: "grand-silicon-architect",
    label: "Grand Silicon Architect",
    category: "rank",
    requirementTr: "Grand Architect rütbesi (Seviye 11+)",
    requirementEn: "Grand Architect tier (Level 11+)",
    isUnlocked: ({ rankOrder }) => rankOrder >= 6,
  },

  // Skill Achievement Titles
  {
    id: "jvm-artisan",
    label: "Spring & JVM Artisan",
    category: "achievement",
    requirementTr: "Java + Spring Boot açık",
    requirementEn: "Java + Spring Boot unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("java-core") && unlockedIds.has("spring-boot"),
  },
  {
    id: "frontend-alchemist",
    label: "Frontend Alchemist",
    category: "achievement",
    requirementTr: "React + JS/TS, Vue/Nuxt, Angular veya Svelte açık",
    requirementEn: "React + JS/TS, Vue/Nuxt, Angular or Svelte unlocked",
    isUnlocked: ({ unlockedIds }) =>
      (unlockedIds.has("react") && unlockedIds.has("typescript")) ||
      unlockedIds.has("nextjs") ||
      unlockedIds.has("vue-nuxt") ||
      unlockedIds.has("angular") ||
      unlockedIds.has("svelte"),
  },
  {
    id: "pythonic-architect",
    label: "Pythonic Architect",
    category: "achievement",
    requirementTr: "Python Core + Python Web APIs açık",
    requirementEn: "Python Core + Python Web APIs unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("python-core") && unlockedIds.has("python-web"),
  },
  {
    id: "go-concurrency-master",
    label: "Go Concurrency Master",
    category: "achievement",
    requirementTr: "Go Services açık",
    requirementEn: "Go Services unlocked",
    isUnlocked: ({ unlockedIds }) => unlockedIds.has("go-backend"),
  },
  {
    id: "dotnet-core-engineer",
    label: ".NET Core Engineer",
    category: "achievement",
    requirementTr: "C# / .NET Core açık",
    requirementEn: "C# / .NET Core unlocked",
    isUnlocked: ({ unlockedIds }) => unlockedIds.has("dotnet-backend"),
  },
  {
    id: "rustacean-systems",
    label: "Rustacean Systems",
    category: "achievement",
    requirementTr: "Rust Systems & Web açık",
    requirementEn: "Rust Systems & Web unlocked",
    isUnlocked: ({ unlockedIds }) => unlockedIds.has("rust-systems"),
  },
  {
    id: "mobile-craftsperson",
    label: "Mobile Craftsperson",
    category: "achievement",
    requirementTr: "Mobile (RN / Flutter) açık",
    requirementEn: "Mobile (RN / Flutter) unlocked",
    isUnlocked: ({ unlockedIds }) => unlockedIds.has("mobile-cross"),
  },
  {
    id: "api-contract-weaver",
    label: "API Contract Weaver",
    category: "achievement",
    requirementTr: "GraphQL & gRPC veya API Security açık",
    requirementEn: "GraphQL & gRPC or API Security unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("graphql-grpc") || unlockedIds.has("api-security"),
  },
  {
    id: "search-vector-sage",
    label: "Search & Vector Sage",
    category: "achievement",
    requirementTr: "Search & Vector DB açık",
    requirementEn: "Search & Vector DB unlocked",
    isUnlocked: ({ unlockedIds }) => unlockedIds.has("search-vector-db"),
  },
  {
    id: "multi-cloud-commander",
    label: "Multi-Cloud Commander",
    category: "achievement",
    requirementTr: "AWS Cloud + GCP & Azure Cloud açık",
    requirementEn: "AWS Cloud + GCP & Azure Cloud unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("aws-cloud") && unlockedIds.has("gcp-azure-cloud"),
  },
  {
    id: "data-guardian",
    label: "Data Layer Guardian",
    category: "achievement",
    requirementTr: "PostgreSQL veya MongoDB açık",
    requirementEn: "PostgreSQL or MongoDB unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("postgresql") || unlockedIds.has("mongodb"),
  },
  {
    id: "container-orchestrator",
    label: "Container Orchestrator",
    category: "achievement",
    requirementTr: "Docker + Kubernetes açık",
    requirementEn: "Docker + Kubernetes unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("docker") && unlockedIds.has("kubernetes"),
  },
  {
    id: "event-stream-weaver",
    label: "Event Stream Weaver",
    category: "achievement",
    requirementTr: "Apache Kafka veya Redis açık",
    requirementEn: "Apache Kafka or Redis unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("apache-kafka") || unlockedIds.has("redis"),
  },
  {
    id: "infra-forger",
    label: "Infrastructure Forger",
    category: "achievement",
    requirementTr: "Terraform veya AWS Cloud açık",
    requirementEn: "Terraform or AWS Cloud unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("terraform") || unlockedIds.has("aws-cloud"),
  },
  {
    id: "cicd-automator",
    label: "CI/CD Automator",
    category: "achievement",
    requirementTr: "GitHub Actions veya Automated Testing açık",
    requirementEn: "GitHub Actions or Automated Testing unlocked",
    isUnlocked: ({ unlockedIds }) =>
      unlockedIds.has("github-actions") || unlockedIds.has("automated-testing"),
  },
  {
    id: "polyglot-specialist",
    label: "Polyglot Specialist",
    category: "achievement",
    requirementTr: "En az 10 yetkinlik açık",
    requirementEn: "At least 10 skills unlocked",
    isUnlocked: ({ unlockedCount }) => unlockedCount >= 10,
  },
];

export function evaluateDeveloperTitles(
  snapshot: GitUpskillSnapshotResponse
): DeveloperTitleOption[] {
  const rankOrder = RANK_ORDER[snapshot.characterRank.code] ?? 1;
  const unlockedIds = new Set(
    snapshot.nodes.filter((n) => n.status === "UNLOCKED").map((n) => n.id)
  );
  const unlockedCount = unlockedIds.size;

  return TITLE_CATALOG.map((def) => ({
    id: def.id,
    label: def.label,
    category: def.category,
    requirementTr: def.requirementTr,
    requirementEn: def.requirementEn,
    unlocked: def.isUnlocked({ rankOrder, unlockedIds, unlockedCount }),
  }));
}

/**
 * Returns the highest earned rank title (or first earned achievement title) as default.
 */
export function getDefaultDeveloperTitleId(
  snapshot: GitUpskillSnapshotResponse
): string | null {
  const evaluated = evaluateDeveloperTitles(snapshot);
  const earnedRank = evaluated.filter((t) => t.unlocked && t.category === "rank");
  if (earnedRank.length > 0) {
    return earnedRank[earnedRank.length - 1].id;
  }
  const firstEarned = evaluated.find((t) => t.unlocked);
  return firstEarned?.id ?? null;
}

/**
 * Safely validates a requested title ID against the user's actually earned titles.
 * Never allows arbitrary user-injected strings or unearned title spoofing.
 */
export function resolveEarnedTitle(
  snapshot: GitUpskillSnapshotResponse,
  requestedTitleId?: string | null
): DeveloperTitleOption | null {
  if (requestedTitleId === "none") {
    return null;
  }
  const evaluated = evaluateDeveloperTitles(snapshot);
  if (requestedTitleId) {
    const match = evaluated.find((t) => t.id === requestedTitleId && t.unlocked);
    if (match) {
      return match;
    }
  }
  const defaultId = getDefaultDeveloperTitleId(snapshot);
  return defaultId ? (evaluated.find((t) => t.id === defaultId) ?? null) : null;
}

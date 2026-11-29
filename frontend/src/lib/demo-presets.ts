import type {
  ActivityEntry,
  BossQuest,
  CharacterRankCode,
  EvaluatedSkillNode,
  NodeStatus,
  SkillCategory,
  SkillEdge,
  SkillEvidence,
  TechTreeSnapshotResponse,
} from "./techtree-types";

interface CatalogSeed {
  id: string;
  name: string;
  category: SkillCategory;
  tier: number;
  maxXp: number;
  prerequisites: string[];
  summary: string;
}

const CATALOG_SEEDS: CatalogSeed[] = [
  { id: "java-core", name: "Java Ecosystem", category: "BACKEND", tier: 1, maxXp: 400, prerequisites: [], summary: "Maven/Java 21 proje mimarisi ve modern JVM standartları." },
  { id: "spring-boot", name: "Spring Boot", category: "BACKEND", tier: 2, maxXp: 500, prerequisites: ["java-core"], summary: "Üretime hazır REST API, Actuator probları ve katmanlı servisler." },
  { id: "spring-security", name: "Spring Security & Auth", category: "BACKEND", tier: 3, maxXp: 520, prerequisites: ["spring-boot"], summary: "Durumsuz JWT/OAuth2 sözleşmeleri, CORS ve API sıkılaştırma." },
  { id: "nodejs-backend", name: "Node.js APIs", category: "BACKEND", tier: 1, maxXp: 420, prerequisites: [], summary: "Express, Fastify veya NestJS tabanlı sunucu tarafı API servisleri." },

  { id: "typescript", name: "TypeScript", category: "FRONTEND", tier: 1, maxXp: 400, prerequisites: [], summary: "Katı tip güvenliği ve paylaşılan sözleşme modellemesi." },
  { id: "react", name: "React", category: "FRONTEND", tier: 2, maxXp: 460, prerequisites: ["typescript"], summary: "Bileşen odaklı arayüz mühendisliği ve durum yönetimi." },
  { id: "nextjs", name: "Next.js App Router", category: "FRONTEND", tier: 3, maxXp: 520, prerequisites: ["react"], summary: "Hibrit SSR/RSC mimarisi, route handler'lar ve standalone derleme." },
  { id: "tailwind-css", name: "Tailwind CSS & UI Craft", category: "FRONTEND", tier: 2, maxXp: 400, prerequisites: ["react"], summary: "Tasarım token'ları, erişilebilir bileşenler ve duyarlı düzenler." },

  { id: "postgresql", name: "PostgreSQL & SQL", category: "DATA_MESSAGING", tier: 1, maxXp: 440, prerequisites: [], summary: "İlişkisel şemalar, JPA/Prisma kalıcılığı ve işlem bütünlüğü." },
  { id: "mongodb", name: "MongoDB & Documents", category: "DATA_MESSAGING", tier: 1, maxXp: 440, prerequisites: [], summary: "Esnek JSON/DAG doküman modelleri ve indeksleme." },
  { id: "redis", name: "Redis Caching", category: "DATA_MESSAGING", tier: 2, maxXp: 440, prerequisites: ["postgresql"], summary: "Düşük gecikmeli önbellek ve dağıtık sayaç altyapısı." },
  { id: "apache-kafka", name: "Apache Kafka Streaming", category: "DATA_MESSAGING", tier: 3, maxXp: 560, prerequisites: ["postgresql"], summary: "Olay güdümlü (event-driven) mimari, topic ve tüketici grupları." },

  { id: "docker", name: "Docker & Multi-Stage", category: "CONTAINERS_ORCHESTRATION", tier: 1, maxXp: 480, prerequisites: [], summary: "Çok aşamalı build, root olmayan imajlar ve Compose orkestrasyonu." },
  { id: "kubernetes", name: "Kubernetes & HPA", category: "CONTAINERS_ORCHESTRATION", tier: 3, maxXp: 600, prerequisites: ["docker"], summary: "Deployment, Service, sağlık probları, güvenlik bağlamı ve HPA." },

  { id: "terraform", name: "Terraform IaC", category: "CLOUD_IAC", tier: 2, maxXp: 540, prerequisites: ["docker"], summary: "Bildirimsel bulut altyapısı, değişken doğrulama ve modülerlik." },
  { id: "aws-cloud", name: "AWS Cloud & S3 / IAM", category: "CLOUD_IAC", tier: 3, maxXp: 580, prerequisites: ["terraform"], summary: "AWS SDK v2/v3, şifreli S3, Presigned URL ve en az yetkili IAM." },

  { id: "github-actions", name: "GitHub Actions CI/CD", category: "CICD_QUALITY", tier: 1, maxXp: 450, prerequisites: [], summary: "Otomatik build, lint, konteyner ve dağıtım boru hatları." },
  { id: "automated-testing", name: "Automated Testing", category: "CICD_QUALITY", tier: 2, maxXp: 500, prerequisites: ["github-actions"], summary: "Birim, MockMvc, Playwright/Vitest ve Testcontainers test paketleri." },
];

export const SKILL_EDGES: SkillEdge[] = CATALOG_SEEDS.flatMap((node) =>
  node.prerequisites.map((fromNodeId) => ({
    fromNodeId,
    toNodeId: node.id,
  }))
);

function xpRequiredForLevel(level: number): number {
  if (level <= 1) return 0;
  const n = level - 1;
  return 75 * n * n + 175 * n;
}

function computeLevel(totalXp: number): number {
  let level = 1;
  while (totalXp >= xpRequiredForLevel(level + 1) && level < 50) {
    level++;
  }
  return level;
}

function rankFromLevel(level: number): {
  code: CharacterRankCode;
  titleTr: string;
  titleEn: string;
  minLevel: number;
} {
  if (level >= 8) {
    return { code: "GRAND_ARCHITECT", titleTr: "Grand Architect", titleEn: "Grand Architect", minLevel: 8 };
  }
  if (level >= 4) {
    return { code: "BATTLEMAGE", titleTr: "Battlemage", titleEn: "Battlemage", minLevel: 4 };
  }
  return { code: "APPRENTICE", titleTr: "Çırak", titleEn: "Apprentice", minLevel: 1 };
}

function computeMastery(xp: number, maxXp: number): number {
  if (xp <= 0 || maxXp <= 0) return 0;
  const ratio = xp / maxXp;
  if (ratio >= 0.9) return 5;
  if (ratio >= 0.7) return 4;
  if (ratio >= 0.5) return 3;
  if (ratio >= 0.3) return 2;
  return 1;
}

const DEMO_QUEST_BANK: Record<string, Omit<BossQuest, "questId" | "targetSkillId" | "targetSkillName" | "prerequisitesMet">> = {
  "spring-boot": {
    bossTitle: "Awaken the Spring Engine",
    difficulty: "NORMAL",
    xpReward: 320,
    brief: "Actuator sağlık probları ve katı DTO validasyonu içeren Spring Boot 3 REST API kur.",
    deliverableArtifact: "backend/pom.xml",
    acceptanceCriteria: [
      "spring-boot-starter-web ve actuator ekle",
      "/actuator/health readiness ve liveness problarını aç",
      "Bean Validation ile istek gövdelerini doğrula",
    ],
  },
  "spring-security": {
    bossTitle: "Ward of the Stateless Sentinel",
    difficulty: "EPIC",
    xpReward: 420,
    brief: "Durumsuz HS256 JWT doğrulaması, IP/kullanıcı Rate Limiting ve sıkı CORS katmanı kur.",
    deliverableArtifact: "SecurityConfig.java",
    acceptanceCriteria: [
      "spring-boot-starter-security bağımlılığını ekle",
      "Açık CORS origin allowlist tanımla",
      "MockMvc güvenlik sınır testleri yaz",
    ],
  },
  "nodejs-backend": {
    bossTitle: "Tame the Async Conduit",
    difficulty: "NORMAL",
    xpReward: 260,
    brief: "Şema doğrulamalı ve temiz hata yönetimli bir Node.js HTTP servisi yayınla.",
    deliverableArtifact: "package.json",
    acceptanceCriteria: [
      "Express, Fastify veya NestJS ekle",
      "İstek gövdelerini Zod ile doğrula",
      "Health check endpoint'i sun",
    ],
  },
  react: {
    bossTitle: "Weave the Reactive Interface",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "Yükleme, boş ve hata durumlarını eksiksiz kapsayan erişilebilir bir React arayüzü inşa et.",
    deliverableArtifact: "frontend/package.json",
    acceptanceCriteria: [
      "Semantik HTML kontrolleri ve klavye erişimi sağla",
      "Loading, empty ve error durumlarını eksiksiz işle",
      "prefers-reduced-motion tercihine uy",
    ],
  },
  nextjs: {
    bossTitle: "Conquer the App Router Spire",
    difficulty: "EPIC",
    xpReward: 400,
    brief: "Standalone konteyner çıktısı ve sunucu route handler'ları ile Next.js App Router uygulaması geliştir.",
    deliverableArtifact: "frontend/next.config.ts",
    acceptanceCriteria: [
      "next/font tipografi yapılandırmasını kur",
      "output: 'standalone' ayarla",
      "next lint ve next build kontrollerini sıfır hatayla geçir",
    ],
  },
  "tailwind-css": {
    bossTitle: "Craft the Obsidian Design Tokens",
    difficulty: "NORMAL",
    xpReward: 260,
    brief: "CSS değişken tabanlı Tailwind token sistemi ve özel hareket eğrileri tanımla.",
    deliverableArtifact: "tailwind.config.ts",
    acceptanceCriteria: [
      "Semantik renk token'ları ve 4.5:1 kontrast sağla",
      "Display, sans ve mono font değişkenlerini bağla",
      "Tek tip Lucide ikon seti kullan",
    ],
  },
  postgresql: {
    bossTitle: "Bind the Relational Vault",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "PostgreSQL üzerinde parametreli sorgular ve şema disiplini ile kalıcılık sağla.",
    deliverableArtifact: "backend/pom.xml",
    acceptanceCriteria: [
      "PostgreSQL sürücüsü ve JPA/Prisma bağla",
      "Üretimde open-in-view kapat",
      "Testcontainers ile sorguları doğrula",
    ],
  },
  mongodb: {
    bossTitle: "Chart the Document Labyrinth",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "Ağaç/DAG anlık görüntülerini MongoDB koleksiyonlarında indekslenmiş anahtarlarla sakla.",
    deliverableArtifact: "backend/pom.xml",
    acceptanceCriteria: [
      "spring-boot-starter-data-mongodb ekle",
      "Kanonikal arama anahtarını indeksle",
      "İç içe DAG dokümanlarını kaydet ve oku",
    ],
  },
  redis: {
    bossTitle: "Harness the Sub-Millisecond Cache",
    difficulty: "EPIC",
    xpReward: 360,
    brief: "Atomik dağıtık rate-limit sayaçları ve sıcak profil önbelleği için Redis entegre et.",
    deliverableArtifact: "backend/pom.xml",
    acceptanceCriteria: [
      "Spring Data Redis veya ioredis ekle",
      "TTL bağlı atomik sayaç işlemleri uygula",
      "Önbellek kesintisinde güvenli fallback sağla",
    ],
  },
  "apache-kafka": {
    bossTitle: "Tame the Event Maelstrom",
    difficulty: "LEGENDARY",
    xpReward: 500,
    brief: "KRaft modunda Apache Kafka ile domain event yayınlayıcı ve idempotent tüketici kur.",
    deliverableArtifact: "infra/docker-compose.yml",
    acceptanceCriteria: [
      "spring-kafka bağımlılığını ekle",
      "Kullanıcı anahtarlı domain event yayınla",
      "EmbeddedKafka ile idempotency testi geçir",
    ],
  },
  kubernetes: {
    bossTitle: "Deploy & Autoscale the Cluster Hydra",
    difficulty: "LEGENDARY",
    xpReward: 520,
    brief: "Sağlık probları, root olmayan güvenlik bağlamı ve HPA içeren Kubernetes manifestleri yaz.",
    deliverableArtifact: "infra/k8s/hpa.yaml",
    acceptanceCriteria: [
      "readinessProbe ve livenessProbe tanımla",
      "runAsNonRoot ve capabilities drop ALL uygula",
      "autoscaling/v2 HorizontalPodAutoscaler ekle",
    ],
  },
  terraform: {
    bossTitle: "Carve the Declarative Monolith",
    difficulty: "EPIC",
    xpReward: 440,
    brief: "Sürüm sabitli sağlayıcılar, değişken doğrulama ve çıktılarla Terraform IaC katmanı kur.",
    deliverableArtifact: "infra/terraform/versions.tf",
    acceptanceCriteria: [
      "required_version ve provider sürüm kısıtı tanımla",
      "Değişkenlere validation blokları ekle",
      "Kaynak ARN/adlarını outputs.tf ile dışa aktar",
    ],
  },
  "aws-cloud": {
    bossTitle: "Fortify the Cloud S3 Vault",
    difficulty: "LEGENDARY",
    xpReward: 520,
    brief: "Public Access Block, SSE şifreleme, TLS zorunluluğu ve en az yetkili IAM ile S3 kur.",
    deliverableArtifact: "infra/terraform/s3.tf",
    acceptanceCriteria: [
      "4 Public Access Block bayrağını true yap",
      "SSE-S3 ve DenyInsecureTransport politikası ekle",
      "IAM yetkisini yalnızca ilgili bucket ARN'i ile sınırla",
    ],
  },
  "github-actions": {
    bossTitle: "Ignite the Continuous Pipeline",
    difficulty: "NORMAL",
    xpReward: 280,
    brief: "Her PR üzerinde test, lint ve üretim derlemesini otomatik doğrulayan CI boru hattı kur.",
    deliverableArtifact: ".github/workflows/ci.yml",
    acceptanceCriteria: [
      ".github/workflows/ altında CI akışı tanımla",
      "En az yetkili GITHUB_TOKEN izinleri ver",
      "Build ve test kapılarını zorunlu tut",
    ],
  },
  "automated-testing": {
    bossTitle: "Defeat the Regression Leviathan",
    difficulty: "EPIC",
    xpReward: 400,
    brief: "CI boru hattına bağlı birim, MockMvc ve Testcontainers entegrasyon test paketi kur.",
    deliverableArtifact: ".github/workflows/ci.yml",
    acceptanceCriteria: [
      "Testcontainers veya Playwright/Vitest ekle",
      "CI içinde testleri otomatik koştur",
      "Hata ve güvenlik sınırlarını test et",
    ],
  },
};

function buildDemoSnapshot(
  presetId: string,
  githubUsername: string,
  scannedRepositories: string[],
  unlockedMap: Record<string, { xp: number; evidences: SkillEvidence[] }>
): TechTreeSnapshotResponse {
  const unlockedIds = new Set(Object.keys(unlockedMap));
  let totalXp = 0;

  const nodes: EvaluatedSkillNode[] = CATALOG_SEEDS.map((seed) => {
    const entry = unlockedMap[seed.id];
    const xp = entry ? Math.min(entry.xp, seed.maxXp) : 0;
    totalXp += xp;

    let status: NodeStatus = "LOCKED";
    if (xp > 0) {
      status = "UNLOCKED";
    } else if (seed.prerequisites.every((p) => unlockedIds.has(p))) {
      status = "AVAILABLE";
    }

    return {
      id: seed.id,
      name: seed.name,
      category: seed.category,
      tier: seed.tier,
      status,
      xp,
      maxXp: seed.maxXp,
      masteryLevel: computeMastery(xp, seed.maxXp),
      prerequisites: seed.prerequisites,
      summary: seed.summary,
      evidences: entry ? entry.evidences : [],
    };
  });

  const level = computeLevel(totalXp);
  const currentLevelFloorXp = xpRequiredForLevel(level);
  const nextLevelXp = xpRequiredForLevel(level + 1);
  const span = Math.max(1, nextLevelXp - currentLevelFloorXp);
  const progressPercent = Math.min(
    100,
    Math.round(((totalXp - currentLevelFloorXp) * 100) / span)
  );
  const characterRank = rankFromLevel(level);

  const bossQuests: BossQuest[] = nodes
    .filter((n) => n.status !== "UNLOCKED")
    .sort((a, b) => {
      const aAvail = a.status === "AVAILABLE" ? 0 : 1;
      const bAvail = b.status === "AVAILABLE" ? 0 : 1;
      if (aAvail !== bAvail) return aAvail - bAvail;
      if (a.tier !== b.tier) return a.tier - b.tier;
      return b.maxXp - a.maxXp;
    })
    .slice(0, 5)
    .map((node) => {
      const blueprint = DEMO_QUEST_BANK[node.id] ?? {
        bossTitle: `Master of ${node.name}`,
        difficulty: node.tier === 3 ? "LEGENDARY" : node.tier === 2 ? "EPIC" : "NORMAL",
        xpReward: Math.round(node.maxXp * 0.6),
        brief: `${node.name} için üretime hazır yapılandırma ve testler ekle.`,
        deliverableArtifact: "README.md",
        acceptanceCriteria: [`${node.name} yapılandırmasını doğrula`, "Otomatik test ekle"],
      };
      return {
        questId: `boss-${node.id}`,
        targetSkillId: node.id,
        targetSkillName: node.name,
        prerequisitesMet: node.status === "AVAILABLE",
        ...blueprint,
      };
    });

  return {
    snapshotId: `demo-${presetId}-2026`,
    githubUsername,
    canonicalUsername: githubUsername.toLowerCase(),
    scannedAt: "2026-11-29T18:30:00Z",
    totalXp,
    level,
    currentLevelFloorXp,
    nextLevelXp,
    progressPercent,
    characterRank,
    unlockedNodesCount: unlockedIds.size,
    totalNodesCount: nodes.length,
    scannedRepositories,
    nodes,
    edges: SKILL_EDGES,
    bossQuests,
  };
}

export type DemoPresetKey = "apprentice" | "battlemage" | "grand-architect";

export interface DemoPresetOption {
  key: DemoPresetKey;
  labelTr: string;
  subtitleTr: string;
  snapshot: TechTreeSnapshotResponse;
  activities: ActivityEntry[];
}

export const DEMO_PRESETS: DemoPresetOption[] = [
  {
    key: "apprentice",
    labelTr: "Çırak",
    subtitleTr: "Seviye 2 • Temel Yığın",
    snapshot: buildDemoSnapshot(
      "apprentice",
      "apprentice-dev",
      ["starter-api", "portfolio-ts"],
      {
        "java-core": {
          xp: 220,
          evidences: [{ repositoryName: "starter-api", filePath: "pom.xml", artifactType: "POM_XML", xpAwarded: 220, summary: "Maven project targeting Java 21" }],
        },
        typescript: {
          xp: 200,
          evidences: [{ repositoryName: "portfolio-ts", filePath: "package.json", artifactType: "PACKAGE_JSON", xpAwarded: 200, summary: "TypeScript configured in package.json" }],
        },
        docker: {
          xp: 210,
          evidences: [{ repositoryName: "starter-api", filePath: "Dockerfile", artifactType: "DOCKERFILE", xpAwarded: 210, summary: "Containerized Dockerfile (slim/alpine base)" }],
        },
      }
    ),
    activities: [
      {
        eventId: "demo-evt-a1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "apprentice-dev",
        summary: "Scanned 2 repositories: 630 XP (Level 2 — Çırak, 3 skills unlocked)",
        occurredAt: "2026-11-29T18:30:00Z",
      },
    ],
  },
  {
    key: "battlemage",
    labelTr: "Battlemage",
    subtitleTr: "Seviye 5 • Full-Stack & CI",
    snapshot: buildDemoSnapshot(
      "battlemage",
      "battlemage-eng",
      ["techtree-api", "techtree-web", "ops-starter"],
      {
        "java-core": {
          xp: 310,
          evidences: [{ repositoryName: "techtree-api", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 310, summary: "Maven project targeting Java 21" }],
        },
        "spring-boot": {
          xp: 340,
          evidences: [{ repositoryName: "techtree-api", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 340, summary: "Spring Boot with Actuator/Validation" }],
        },
        "spring-security": {
          xp: 300,
          evidences: [{ repositoryName: "techtree-api", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 300, summary: "Spring Security dependency detected" }],
        },
        typescript: {
          xp: 260,
          evidences: [{ repositoryName: "techtree-web", filePath: "frontend/package.json", artifactType: "PACKAGE_JSON", xpAwarded: 260, summary: "TypeScript configured in package.json" }],
        },
        react: {
          xp: 280,
          evidences: [{ repositoryName: "techtree-web", filePath: "frontend/package.json", artifactType: "PACKAGE_JSON", xpAwarded: 280, summary: "React UI framework" }],
        },
        nextjs: {
          xp: 310,
          evidences: [{ repositoryName: "techtree-web", filePath: "frontend/package.json", artifactType: "PACKAGE_JSON", xpAwarded: 310, summary: "Next.js web application" }],
        },
        postgresql: {
          xp: 250,
          evidences: [{ repositoryName: "techtree-api", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 250, summary: "PostgreSQL / Spring Data JPA persistence" }],
        },
        docker: {
          xp: 340,
          evidences: [{ repositoryName: "ops-starter", filePath: "Dockerfile", artifactType: "DOCKERFILE", xpAwarded: 340, summary: "Hardened Dockerfile (multi-stage build, non-root USER)" }],
        },
        "github-actions": {
          xp: 260,
          evidences: [{ repositoryName: "techtree-api", filePath: ".github/workflows/ci.yml", artifactType: "GITHUB_WORKFLOW", xpAwarded: 260, summary: "GitHub Actions CI/CD (scoped GITHUB_TOKEN permissions)" }],
        },
      }
    ),
    activities: [
      {
        eventId: "demo-evt-b2",
        eventType: "USER_LEVELED_UP",
        canonicalUsername: "battlemage-eng",
        summary: "Evolved from Çırak to Battlemage (Level 3 -> 5, 2650 XP)",
        occurredAt: "2026-11-29T18:30:02Z",
      },
      {
        eventId: "demo-evt-b1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "battlemage-eng",
        summary: "Scanned 3 repositories: 2650 XP (Level 5 — Battlemage, 9 skills unlocked)",
        occurredAt: "2026-11-29T18:30:00Z",
      },
    ],
  },
  {
    key: "grand-architect",
    labelTr: "Grand Architect",
    subtitleTr: "Seviye 9 • Cloud-Native",
    snapshot: buildDemoSnapshot(
      "grand-architect",
      "grand-architect",
      ["TechTree", "event-mesh-platform", "cloud-infra-modules"],
      {
        "java-core": {
          xp: 390,
          evidences: [{ repositoryName: "TechTree", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 390, summary: "Maven project targeting Java 21" }],
        },
        "spring-boot": {
          xp: 460,
          evidences: [{ repositoryName: "TechTree", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 460, summary: "Spring Boot with Actuator/Validation" }],
        },
        "spring-security": {
          xp: 450,
          evidences: [{ repositoryName: "TechTree", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 450, summary: "Spring Security + stateless HS256 JWT + rate limits" }],
        },
        typescript: {
          xp: 360,
          evidences: [{ repositoryName: "TechTree", filePath: "frontend/package.json", artifactType: "PACKAGE_JSON", xpAwarded: 360, summary: "Strict TypeScript contracts" }],
        },
        react: {
          xp: 410,
          evidences: [{ repositoryName: "TechTree", filePath: "frontend/package.json", artifactType: "PACKAGE_JSON", xpAwarded: 410, summary: "React 19 interactive DAG UI" }],
        },
        nextjs: {
          xp: 470,
          evidences: [{ repositoryName: "TechTree", filePath: "frontend/package.json", artifactType: "PACKAGE_JSON", xpAwarded: 470, summary: "Next.js 15 App Router + @resvg/resvg-js" }],
        },
        "tailwind-css": {
          xp: 360,
          evidences: [{ repositoryName: "TechTree", filePath: "frontend/package.json", artifactType: "PACKAGE_JSON", xpAwarded: 360, summary: "Tailwind CSS with component token utilities" }],
        },
        postgresql: {
          xp: 390,
          evidences: [{ repositoryName: "TechTree", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 390, summary: "PostgreSQL / Spring Data JPA persistence" }],
        },
        mongodb: {
          xp: 380,
          evidences: [{ repositoryName: "TechTree", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 380, summary: "MongoDB DAG snapshot documents" }],
        },
        "apache-kafka": {
          xp: 490,
          evidences: [{ repositoryName: "event-mesh-platform", filePath: "pom.xml", artifactType: "POM_XML", xpAwarded: 490, summary: "Apache Kafka KRaft event streaming & idempotency" }],
        },
        docker: {
          xp: 450,
          evidences: [{ repositoryName: "TechTree", filePath: "backend/Dockerfile", artifactType: "DOCKERFILE", xpAwarded: 450, summary: "Hardened Dockerfile (multi-stage build, non-root USER, slim/alpine base)" }],
        },
        kubernetes: {
          xp: 540,
          evidences: [{ repositoryName: "TechTree", filePath: "infra/k8s/hpa.yaml", artifactType: "KUBERNETES_MANIFEST", xpAwarded: 540, summary: "Kubernetes Deployment/HPA (HPA autoscaling, health probes, pod securityContext)" }],
        },
        terraform: {
          xp: 480,
          evidences: [{ repositoryName: "cloud-infra-modules", filePath: "infra/terraform/versions.tf", artifactType: "TERRAFORM", xpAwarded: 480, summary: "Terraform IaC (pinned provider versions, variable validation)" }],
        },
        "aws-cloud": {
          xp: 520,
          evidences: [{ repositoryName: "TechTree", filePath: "infra/terraform/s3.tf", artifactType: "TERRAFORM", xpAwarded: 520, summary: "Hardened AWS Terraform (S3 Public Access Block, S3 SSE encryption, least-privilege IAM)" }],
        },
        "github-actions": {
          xp: 390,
          evidences: [{ repositoryName: "event-mesh-platform", filePath: ".github/workflows/ci.yml", artifactType: "GITHUB_WORKFLOW", xpAwarded: 390, summary: "GitHub Actions CI/CD (matrix builds, scoped permissions)" }],
        },
        "automated-testing": {
          xp: 440,
          evidences: [{ repositoryName: "TechTree", filePath: "backend/pom.xml", artifactType: "POM_XML", xpAwarded: 440, summary: "JUnit 5 + EmbeddedKafka + Testcontainers suites" }],
        },
      }
    ),
    activities: [
      {
        eventId: "demo-evt-g3",
        eventType: "CARD_ASSET_READY",
        canonicalUsername: "grand-architect",
        summary: "Holographic card asset stored (image/png, 48210 bytes)",
        occurredAt: "2026-11-29T18:30:05Z",
      },
      {
        eventId: "demo-evt-g2",
        eventType: "USER_LEVELED_UP",
        canonicalUsername: "grand-architect",
        summary: "Evolved from Battlemage to Grand Architect (Level 7 -> 9, 6980 XP)",
        occurredAt: "2026-11-29T18:30:02Z",
      },
      {
        eventId: "demo-evt-g1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "grand-architect",
        summary: "Scanned 3 repositories: 6980 XP (Level 9 — Grand Architect, 16 skills unlocked)",
        occurredAt: "2026-11-29T18:30:00Z",
      },
    ],
  },
];

export function findDemoPreset(keyOrUsername?: string | null): DemoPresetOption | undefined {
  if (!keyOrUsername) return undefined;
  const normalized = keyOrUsername.trim().toLowerCase();
  return DEMO_PRESETS.find(
    (p) =>
      p.key === normalized ||
      p.snapshot.canonicalUsername === normalized
  );
}

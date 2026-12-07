import type {
  ActivityEntry,
  BossQuest,
  CharacterRankCode,
  EvaluatedSkillNode,
  LeaderboardEntry,
  LeaderboardResponse,
  NodeStatus,
  SkillCategory,
  SkillEdge,
  SkillEvidence,
  GitUpskillSnapshotResponse,
} from "./gitupskill-types";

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
  // Backend & API (10 nodes)
  { id: "java-core", name: "Java / Kotlin JVM", category: "BACKEND", tier: 1, maxXp: 460, prerequisites: [], summary: "Maven/Gradle JVM mimarisi, Java 17/21 ve Kotlin mühendisliği." },
  { id: "spring-boot", name: "Spring Boot & Ktor", category: "BACKEND", tier: 2, maxXp: 540, prerequisites: ["java-core"], summary: "Üretime hazır REST API, Actuator probları, Ktor ve katmanlı servisler." },
  { id: "nodejs-backend", name: "Node.js APIs", category: "BACKEND", tier: 1, maxXp: 460, prerequisites: [], summary: "Express, Fastify, Hono veya NestJS tabanlı sunucu tarafı API servisleri." },
  { id: "python-core", name: "Python Core", category: "BACKEND", tier: 1, maxXp: 460, prerequisites: [], summary: "Modern Python paketleme (pyproject.toml, requirements) ve tip güvenliği." },
  { id: "python-web", name: "Python Web APIs", category: "BACKEND", tier: 2, maxXp: 540, prerequisites: ["python-core"], summary: "FastAPI, Django veya Flask ile yüksek verimli Python web servisleri." },
  { id: "go-backend", name: "Go Services", category: "BACKEND", tier: 1, maxXp: 520, prerequisites: [], summary: "Eşzamanlı Go mikroservisleri ve HTTP framework'leri (Gin, Echo, Fiber, Chi)." },
  { id: "dotnet-backend", name: "C# / .NET Core", category: "BACKEND", tier: 1, maxXp: 520, prerequisites: [], summary: "Modern .NET 8/9 ASP.NET Core Web API ve bağımlılık enjeksiyonu." },
  { id: "rust-systems", name: "Rust Systems & Web", category: "BACKEND", tier: 2, maxXp: 540, prerequisites: [], summary: "Bellek güvenli Rust servisleri ve asenkron çalışma ortamları (Tokio, Axum, Actix)." },
  { id: "graphql-grpc", name: "GraphQL & gRPC APIs", category: "BACKEND", tier: 2, maxXp: 520, prerequisites: [], summary: "Şema odaklı GraphQL, Apollo, tRPC ve yüksek hızlı gRPC/Protobuf sözleşmeleri." },
  { id: "api-security", name: "API Security & Auth", category: "BACKEND", tier: 3, maxXp: 560, prerequisites: [], summary: "Çok dilli JWT/OAuth2/OIDC doğrulama, Helmet/CORS ve hız sınırlama." },

  // Frontend & Mobile (9 nodes)
  { id: "typescript", name: "JavaScript / TypeScript", category: "FRONTEND", tier: 1, maxXp: 460, prerequisites: [], summary: "Modern ES6+ JavaScript, bundler'lar (Vite/ESM) ve katı TypeScript disiplini." },
  { id: "react", name: "React", category: "FRONTEND", tier: 2, maxXp: 500, prerequisites: ["typescript"], summary: "Bileşen odaklı arayüz mühendisliği ve erişilebilir etkileşim." },
  { id: "nextjs", name: "Next.js App Router", category: "FRONTEND", tier: 3, maxXp: 540, prerequisites: ["react"], summary: "Hibrit SSR/RSC mimarisi, route handler'lar ve standalone derleme." },
  { id: "tailwind-css", name: "Tailwind CSS & UI", category: "FRONTEND", tier: 2, maxXp: 440, prerequisites: [], summary: "Tasarım token'ları, erişilebilir bileşenler ve duyarlı düzenler." },
  { id: "vue-nuxt", name: "Vue & Nuxt", category: "FRONTEND", tier: 2, maxXp: 500, prerequisites: ["typescript"], summary: "Vue 3 Composition API ve full-stack Nuxt web uygulamaları." },
  { id: "angular", name: "Angular", category: "FRONTEND", tier: 2, maxXp: 500, prerequisites: ["typescript"], summary: "Kurumsal Angular standalone bileşenleri, RxJS ve bağımlılık enjeksiyonu." },
  { id: "svelte", name: "Svelte & SvelteKit", category: "FRONTEND", tier: 2, maxXp: 500, prerequisites: ["typescript"], summary: "Derlenen reaktif Svelte arayüzleri ve SvelteKit sunucu odaklı mimari." },
  { id: "state-data-layer", name: "State & Data Layer", category: "FRONTEND", tier: 2, maxXp: 480, prerequisites: [], summary: "İstemci önbellek ve durum yönetimi (TanStack Query, Redux Toolkit, Zustand, Pinia)." },
  { id: "mobile-cross", name: "Mobile (RN / Flutter)", category: "FRONTEND", tier: 2, maxXp: 520, prerequisites: [], summary: "React Native, Expo veya Flutter ile çapraz platform mobil uygulamalar." },

  // Data, Cache & Messaging (5 nodes)
  { id: "postgresql", name: "Relational SQL & ORMs", category: "DATA_MESSAGING", tier: 1, maxXp: 480, prerequisites: [], summary: "PostgreSQL, MySQL, SQLite ve tipli ORM'ler (JPA, Prisma, Drizzle, EF Core, SQLAlchemy)." },
  { id: "mongodb", name: "MongoDB & Document DB", category: "DATA_MESSAGING", tier: 1, maxXp: 460, prerequisites: [], summary: "Esnek JSON/DAG doküman kalıcılığı, Mongoose/ODM ve indeksleme." },
  { id: "redis", name: "Redis Caching", category: "DATA_MESSAGING", tier: 2, maxXp: 480, prerequisites: [], summary: "Düşük gecikmeli önbellek, dağıtık hız sınır sayaçları ve pub/sub." },
  { id: "apache-kafka", name: "Event & Message Brokers", category: "DATA_MESSAGING", tier: 3, maxXp: 560, prerequisites: [], summary: "Apache Kafka, RabbitMQ, NATS veya BullMQ ile olay güdümlü akışlar." },
  { id: "search-vector-db", name: "Search & Vector DB", category: "DATA_MESSAGING", tier: 3, maxXp: 540, prerequisites: [], summary: "Elasticsearch, OpenSearch, pgvector, Qdrant veya Pinecone ile arama/vektör indeksleme." },

  // Containers & Cloud IaC (5 nodes)
  { id: "docker", name: "Docker & Containers", category: "CONTAINERS_ORCHESTRATION", tier: 1, maxXp: 500, prerequisites: [], summary: "Çok aşamalı build, root olmayan imajlar ve Compose orkestrasyonu." },
  { id: "kubernetes", name: "Kubernetes & Scaling", category: "CONTAINERS_ORCHESTRATION", tier: 3, maxXp: 600, prerequisites: ["docker"], summary: "Deployment, Service, sağlık probları, güvenlik bağlamı ve HPA." },
  { id: "terraform", name: "IaC (Terraform / Pulumi)", category: "CLOUD_IAC", tier: 2, maxXp: 540, prerequisites: ["docker"], summary: "Terraform, OpenTofu veya Pulumi ile bildirimsel bulut altyapısı." },
  { id: "aws-cloud", name: "AWS Cloud & S3 / IAM", category: "CLOUD_IAC", tier: 3, maxXp: 580, prerequisites: ["terraform"], summary: "AWS SDK, şifreli S3, Presigned URL ve en az yetkili IAM." },
  { id: "gcp-azure-cloud", name: "GCP & Azure Cloud", category: "CLOUD_IAC", tier: 3, maxXp: 580, prerequisites: ["terraform"], summary: "Google Cloud Platform ve Microsoft Azure SDK/IaC kaynak yönetimi." },

  // CI/CD & Quality (2 nodes)
  { id: "github-actions", name: "CI/CD Pipelines", category: "CICD_QUALITY", tier: 1, maxXp: 480, prerequisites: [], summary: "GitHub Actions ve GitLab CI ile otomatik build, lint ve dağıtım hatları." },
  { id: "automated-testing", name: "Automated Testing", category: "CICD_QUALITY", tier: 2, maxXp: 540, prerequisites: ["github-actions"], summary: "JUnit/Testcontainers, Vitest/Playwright, pytest, go test ve xUnit test paketleri." },
];

export const SKILL_EDGES: SkillEdge[] = CATALOG_SEEDS.flatMap((node) =>
  node.prerequisites.map((fromNodeId) => ({
    fromNodeId,
    toNodeId: node.id,
  }))
);

/**
 * Synced 1:1 with backend XpCalculationEngine.xpRequiredForLevel(level):
 * L1=0, L2=160 (Bronze), L3=400, L4=720 (Silver), L5=1120, L6=1600 (Gold),
 * L7=2160, L8=2800 (Platinum), L9=3520, L10=4320 (Diamond), L11=5200+ (Grand Architect)
 */
function xpRequiredForLevel(level: number): number {
  if (level <= 1) return 0;
  const n = level - 1;
  return 40 * n * n + 120 * n;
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
  if (level >= 11) {
    return { code: "GRAND_ARCHITECT", titleTr: "Grand Architect", titleEn: "Grand Architect", minLevel: 11 };
  }
  if (level >= 9) {
    return { code: "DIAMOND", titleTr: "Diamond", titleEn: "Diamond", minLevel: 9 };
  }
  if (level >= 7) {
    return { code: "PLATINUM", titleTr: "Platinum", titleEn: "Platinum", minLevel: 7 };
  }
  if (level >= 5) {
    return { code: "GOLD", titleTr: "Gold", titleEn: "Gold", minLevel: 5 };
  }
  if (level >= 3) {
    return { code: "SILVER", titleTr: "Silver", titleEn: "Silver", minLevel: 3 };
  }
  return { code: "BRONZE", titleTr: "Bronze", titleEn: "Bronze", minLevel: 1 };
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

const DEMO_QUEST_BANK: Record<
  string,
  Omit<BossQuest, "questId" | "targetSkillId" | "targetSkillName" | "prerequisitesMet">
> = {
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
  "api-security": {
    bossTitle: "Ward of the Stateless Sentinel",
    difficulty: "EPIC",
    xpReward: 440,
    brief: "Durumsuz JWT/OAuth2 doğrulaması, IP/kullanıcı Rate Limiting ve sıkı CORS katmanı kur.",
    deliverableArtifact: "SecurityConfig / auth middleware",
    acceptanceCriteria: [
      "JWT/OAuth2 veya Spring Security/Helmet bağımlılığını ekle",
      "Açık CORS origin allowlist tanımla",
      "401/403/429 güvenlik sınır testleri yaz",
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
  "java-core": {
    bossTitle: "Forge the JVM Citadel",
    difficulty: "NORMAL",
    xpReward: 260,
    brief: "Tekrarlanabilir wrapper ve katı derleme ayarlarıyla Java 21 veya Kotlin Maven/Gradle servisi kur.",
    deliverableArtifact: "pom.xml / build.gradle.kts",
    acceptanceCriteria: [
      "Java 21 veya Kotlin JVM hedefle",
      "Maven veya Gradle wrapper ekle",
      "JUnit 5 birim testleri yaz",
    ],
  },
  "python-core": {
    bossTitle: "Weave the Pythonic Core",
    difficulty: "NORMAL",
    xpReward: 260,
    brief: "pyproject.toml, tip ipuçları ve sabitlenmiş bağımlılıklarla temiz bir Python projesi yapılandır.",
    deliverableArtifact: "pyproject.toml",
    acceptanceCriteria: [
      "pyproject.toml içinde proje metaverilerini tanımla",
      "Çalışma zamanı ve geliştirme bağımlılıklarını sabitle",
      "pytest birim testleri ekle",
    ],
  },
  "python-web": {
    bossTitle: "Ignite the FastAPI Reactor",
    difficulty: "NORMAL",
    xpReward: 320,
    brief: "Pydantic doğrulamasıyla FastAPI, Django veya Flask tabanlı tip güvenli Python REST API yayınla.",
    deliverableArtifact: "pyproject.toml",
    acceptanceCriteria: [
      "FastAPI, Django veya Flask yapılandır",
      "Pydantic istek/yanıt modellerini zorunlu kıl",
      "API uç noktaları için entegrasyon testleri yaz",
    ],
  },
  "go-backend": {
    bossTitle: "Unleash the Go Concurrency Core",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "go.mod, yapılandırılmış yönlendirme (Gin/Echo/Fiber/Chi) ve tablo tabanlı testlerle hızlı Go servisi geliştir.",
    deliverableArtifact: "go.mod",
    acceptanceCriteria: [
      "Go 1.22+ hedefleyen go.mod oluştur",
      "Graceful shutdown destekli HTTP sunucusu aç",
      "*_test.go test kapsamı ekle",
    ],
  },
  "dotnet-backend": {
    bossTitle: "Forge the .NET Core Bastion",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "Tip güvenli minimal endpoint, sağlık kontrolleri ve xUnit testleriyle ASP.NET Core 8/9 API kur.",
    deliverableArtifact: "App.csproj",
    acceptanceCriteria: [
      "net8.0 veya net9.0 Web SDK hedefle",
      "Health check ve OpenAPI yapılandır",
      "xUnit veya NUnit test projesi ekle",
    ],
  },
  "rust-systems": {
    bossTitle: "Master the Borrow Checker",
    difficulty: "EPIC",
    xpReward: 380,
    brief: "Cargo, Tokio ve Axum veya Actix-web ile sıfır maliyetli asenkron bir Rust servisi geliştir.",
    deliverableArtifact: "Cargo.toml",
    acceptanceCriteria: [
      "Cargo.toml içine Tokio + Axum/Actix-web ekle",
      "Sıfır clippy uyarısı zorunlu kıl",
      "cargo test entegrasyon kontrollerini ekle",
    ],
  },
  "graphql-grpc": {
    bossTitle: "Bind the Typed Contract Mesh",
    difficulty: "EPIC",
    xpReward: 380,
    brief: "Sıkı tip üretimiyle şema odaklı GraphQL, tRPC veya gRPC/Protobuf API sözleşmesi sun.",
    deliverableArtifact: "schema.graphql / *.proto",
    acceptanceCriteria: [
      "GraphQL, Apollo, tRPC veya gRPC bağımlılığı ekle",
      "Tip güvenli şema/proto sözleşmesi tanımla",
      "Resolver ve kontratları testlerle doğrula",
    ],
  },
  typescript: {
    bossTitle: "Inscribe the JS / Type Grimoire",
    difficulty: "NORMAL",
    xpReward: 260,
    brief: "Temiz ESM modülleri ve lint kurallarıyla modern ES6+ JavaScript veya strict TypeScript kod tabanı kur.",
    deliverableArtifact: "package.json / tsconfig.json",
    acceptanceCriteria: [
      "Modern ESM (\"type\": \"module\") veya Vite/bundler kurulumu yap",
      "Tip güvenliği bonusu için strict TypeScript (\"strict\": true) ekle",
      "lint ve typecheck/build komutlarını tanımla",
    ],
  },
  "vue-nuxt": {
    bossTitle: "Sculpt the Vue Composition Forge",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "Composition API ve modüler composable yapısıyla tip güvenli bir Vue 3 veya Nuxt uygulaması geliştir.",
    deliverableArtifact: "package.json",
    acceptanceCriteria: [
      "TypeScript destekli Vue 3 veya Nuxt ekle",
      "Yeniden kullanılabilir composable fonksiyonları ayır",
      "Vitest bileşen testleri ekle",
    ],
  },
  angular: {
    bossTitle: "Command the Angular Citadel",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "Standalone bileşenler, Signals/RxJS ve strict template ayarlarıyla modern bir Angular uygulaması kur.",
    deliverableArtifact: "package.json",
    acceptanceCriteria: [
      "@angular/core standalone mimarisini yapılandır",
      "tsconfig içinde strictTemplates etkinleştir",
      "Çekirdek servisleri birim testleriyle kapsa",
    ],
  },
  svelte: {
    bossTitle: "Compile the Reactive Edge",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "Sunucu load fonksiyonları ve aşamalı iyileştirme ile yalın bir Svelte / SvelteKit uygulaması yayınla.",
    deliverableArtifact: "package.json",
    acceptanceCriteria: [
      "TypeScript destekli Svelte veya SvelteKit kur",
      "Veri yükleme için sunucu load fonksiyonları kullan",
      "CI içinde build ve typecheck doğrulaması ekle",
    ],
  },
  "state-data-layer": {
    bossTitle: "Architect the Client Cache Layer",
    difficulty: "NORMAL",
    xpReward: 300,
    brief: "TanStack Query, Redux Toolkit, Zustand veya Pinia ile sunucu durumunu ve önbelleği temiz yönet.",
    deliverableArtifact: "package.json",
    acceptanceCriteria: [
      "TanStack Query, Zustand, Redux Toolkit veya Pinia entegre et",
      "Stale, error ve retry durumlarını eksiksiz işle",
      "Gereksiz ağ şelalelerini (waterfall) önle",
    ],
  },
  "mobile-cross": {
    bossTitle: "Launch the Cross-Platform Fleet",
    difficulty: "EPIC",
    xpReward: 380,
    brief: "React Native/Expo veya Flutter ile çevrimdışı dayanıklı çapraz platform mobil istemci geliştir.",
    deliverableArtifact: "package.json / pubspec.yaml",
    acceptanceCriteria: [
      "React Native/Expo veya Flutter pubspec.yaml yapılandır",
      "Navigasyon ve durum katmanını temiz ayır",
      "Widget veya bileşen testleri ekle",
    ],
  },
  "search-vector-db": {
    bossTitle: "Index the Semantic Abyss",
    difficulty: "LEGENDARY",
    xpReward: 480,
    brief: "Elasticsearch, OpenSearch, pgvector, Qdrant veya Pinecone ile tam metin veya vektör arama katmanı kur.",
    deliverableArtifact: "package.json / pyproject.toml",
    acceptanceCriteria: [
      "Elasticsearch, OpenSearch, pgvector, Qdrant veya Pinecone istemcisi ekle",
      "Açık indeks eşlemeleri veya vektör boyutları tanımla",
      "Arama alaka düzeyi test senaryoları yaz",
    ],
  },
  docker: {
    bossTitle: "Seal the Multi-Stage Forge",
    difficulty: "NORMAL",
    xpReward: 320,
    brief: "Root olmayan kullanıcıyla çalışan çok aşamalı (multi-stage) Dockerfile ile uygulamanı paketle.",
    deliverableArtifact: "Dockerfile",
    acceptanceCriteria: [
      "Çok aşamalı FROM ... AS build/runtime yapısı kullan",
      "Özel bir non-root USER tanımla",
      "Slim, alpine veya distroless taban imajı seç",
    ],
  },
  "gcp-azure-cloud": {
    bossTitle: "Command the Multi-Cloud Horizon",
    difficulty: "LEGENDARY",
    xpReward: 520,
    brief: "En az yetkili IAM ve IaC ile Google Cloud Platform veya Microsoft Azure servislerini entegre et.",
    deliverableArtifact: "infra/terraform/cloud.tf",
    acceptanceCriteria: [
      "GCP veya Azure SDK / Terraform sağlayıcısını yapılandır",
      "Workload Identity veya Managed Identity kimlik doğrulaması kullan",
      "Şifreli depolama veya bilgi işlem kaynaklarını bildirimsel tanımla",
    ],
  },
};

function ev(
  repositoryName: string,
  filePath: string,
  artifactType: SkillEvidence["artifactType"],
  xpAwarded: number,
  summary: string
): { xp: number; evidences: SkillEvidence[] } {
  return {
    xp: xpAwarded,
    evidences: [{ repositoryName, filePath, artifactType, xpAwarded, summary }],
  };
}

function buildDemoSnapshot(
  presetId: string,
  githubUsername: string,
  scannedRepositories: string[],
  unlockedMap: Record<string, { xp: number; evidences: SkillEvidence[] }>
): GitUpskillSnapshotResponse {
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

  const activeCategories = new Set<SkillCategory>(
    nodes.filter((n) => n.status === "UNLOCKED").map((n) => n.category)
  );
  const complementaryCategories = new Set<SkillCategory>([
    "CONTAINERS_ORCHESTRATION",
    "CICD_QUALITY",
    "DATA_MESSAGING",
    "CLOUD_IAC",
  ]);
  const alternativeLanguageRoots = new Set<string>([
    "java-core",
    "nodejs-backend",
    "python-core",
    "go-backend",
    "dotnet-backend",
    "rust-systems",
    "typescript",
    "mobile-cross",
  ]);

  const priorityBucket = (node: EvaluatedSkillNode): number => {
    const inActive = activeCategories.has(node.category);
    if (node.status === "AVAILABLE") {
      if (inActive && !alternativeLanguageRoots.has(node.id)) return 0;
      if (complementaryCategories.has(node.category)) return 1;
      return 2;
    }
    return inActive ? 3 : 4;
  };

  const bossQuests: BossQuest[] = nodes
    .filter((n) => n.status !== "UNLOCKED")
    .sort((a, b) => {
      const bucketDiff = priorityBucket(a) - priorityBucket(b);
      if (bucketDiff !== 0) return bucketDiff;
      if (a.tier !== b.tier) return a.tier - b.tier;
      if (a.maxXp !== b.maxXp) return b.maxXp - a.maxXp;
      return a.id.localeCompare(b.id);
    })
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
    scannedAt: "2026-11-29T20:00:00Z",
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

export type DemoPresetKey =
  | "bronze"
  | "silver"
  | "gold"
  | "platinum"
  | "diamond"
  | "grand-architect";

export interface DemoPresetOption {
  key: DemoPresetKey;
  labelTr: string;
  levelRangeTr: string;
  accentDot: string;
  snapshot: GitUpskillSnapshotResponse;
  activities: ActivityEntry[];
}

export const DEMO_PRESETS: DemoPresetOption[] = [
  {
    key: "bronze",
    labelTr: "Bronze",
    levelRangeTr: "Lvl 1–2",
    accentDot: "bg-[#CD8A5C]",
    snapshot: buildDemoSnapshot("bronze", "octocat", ["hello-maven"], {
      "java-core": ev("hello-maven", "pom.xml", "POM_XML", 280, "Maven project targeting Java 21"),
    }),
    activities: [
      {
        eventId: "demo-evt-bronze-1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "octocat",
        summary: "Scanned 1 repository: 280 XP (Level 2 — Bronze, 1 skill unlocked)",
        occurredAt: "2026-11-29T20:00:00Z",
      },
    ],
  },
  {
    key: "silver",
    labelTr: "Silver",
    levelRangeTr: "Lvl 3–4",
    accentDot: "bg-slate-300",
    snapshot: buildDemoSnapshot("silver", "octocat", ["starter-api", "web-ui"], {
      "java-core": ev("starter-api", "pom.xml", "POM_XML", 260, "Maven project targeting Java 21"),
      typescript: ev("web-ui", "package.json", "PACKAGE_JSON", 240, "Strict TypeScript contracts"),
      docker: ev("starter-api", "Dockerfile", "DOCKERFILE", 240, "Containerized Alpine Dockerfile"),
      "github-actions": ev("starter-api", ".github/workflows/ci.yml", "GITHUB_WORKFLOW", 220, "GitHub Actions CI build check"),
    }),
    activities: [
      {
        eventId: "demo-evt-silver-2",
        eventType: "USER_LEVELED_UP",
        canonicalUsername: "octocat",
        summary: "Evolved from Bronze to Silver (Level 2 -> 4, 960 XP)",
        occurredAt: "2026-11-29T20:00:02Z",
      },
      {
        eventId: "demo-evt-silver-1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "octocat",
        summary: "Scanned 2 repositories: 960 XP (Level 4 — Silver, 4 skills unlocked)",
        occurredAt: "2026-11-29T20:00:00Z",
      },
    ],
  },
  {
    key: "gold",
    labelTr: "Gold",
    levelRangeTr: "Lvl 5–6",
    accentDot: "bg-amber-400",
    snapshot: buildDemoSnapshot("gold", "octocat", ["gitupskill-api", "gitupskill-web"], {
      "java-core": ev("gitupskill-api", "backend/pom.xml", "POM_XML", 300, "Maven project targeting Java 21"),
      "spring-boot": ev("gitupskill-api", "backend/pom.xml", "POM_XML", 340, "Spring Boot 3 with Actuator & Validation"),
      typescript: ev("gitupskill-web", "frontend/package.json", "PACKAGE_JSON", 260, "Strict TypeScript contracts"),
      react: ev("gitupskill-web", "frontend/package.json", "PACKAGE_JSON", 290, "React 19 component architecture"),
      postgresql: ev("gitupskill-api", "backend/pom.xml", "POM_XML", 280, "PostgreSQL + Spring Data JPA"),
      docker: ev("gitupskill-api", "backend/Dockerfile", "DOCKERFILE", 320, "Multi-stage non-root Dockerfile"),
      "github-actions": ev("gitupskill-api", ".github/workflows/ci.yml", "GITHUB_WORKFLOW", 260, "GitHub Actions CI pipeline"),
    }),
    activities: [
      {
        eventId: "demo-evt-gold-2",
        eventType: "USER_LEVELED_UP",
        canonicalUsername: "octocat",
        summary: "Evolved from Silver to Gold (Level 4 -> 6, 2050 XP)",
        occurredAt: "2026-11-29T20:00:02Z",
      },
      {
        eventId: "demo-evt-gold-1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "octocat",
        summary: "Scanned 2 repositories: 2050 XP (Level 6 — Gold, 7 skills unlocked)",
        occurredAt: "2026-11-29T20:00:00Z",
      },
    ],
  },
  {
    key: "platinum",
    labelTr: "Platinum",
    levelRangeTr: "Lvl 7–8",
    accentDot: "bg-[#22D3EE]",
    snapshot: buildDemoSnapshot(
      "platinum",
      "octocat",
      ["gitupskill-api", "gitupskill-web", "cloud-ops"],
      {
        "java-core": ev("gitupskill-api", "backend/pom.xml", "POM_XML", 340, "Maven project targeting Java 21"),
        "spring-boot": ev("gitupskill-api", "backend/pom.xml", "POM_XML", 390, "Spring Boot 3 with Actuator & Validation"),
        "api-security": ev("gitupskill-api", "backend/pom.xml", "POM_XML", 380, "Stateless HS256 JWT + Rate Limiting"),
        typescript: ev("gitupskill-web", "frontend/package.json", "PACKAGE_JSON", 310, "Strict TypeScript contracts"),
        react: ev("gitupskill-web", "frontend/package.json", "PACKAGE_JSON", 340, "React 19 UI engineering"),
        nextjs: ev("gitupskill-web", "frontend/package.json", "PACKAGE_JSON", 390, "Next.js 15 App Router standalone"),
        "tailwind-css": ev("gitupskill-web", "frontend/package.json", "PACKAGE_JSON", 300, "Tokenized Tailwind design system"),
        postgresql: ev("gitupskill-api", "backend/pom.xml", "POM_XML", 330, "PostgreSQL + Spring Data JPA"),
        docker: ev("cloud-ops", "backend/Dockerfile", "DOCKERFILE", 360, "Hardened multi-stage Dockerfile"),
        "github-actions": ev("cloud-ops", ".github/workflows/ci.yml", "GITHUB_WORKFLOW", 340, "Scoped CI/CD pipeline"),
      }
    ),
    activities: [
      {
        eventId: "demo-evt-plat-2",
        eventType: "USER_LEVELED_UP",
        canonicalUsername: "octocat",
        summary: "Evolved from Gold to Platinum (Level 6 -> 8, 3480 XP)",
        occurredAt: "2026-11-29T20:00:02Z",
      },
      {
        eventId: "demo-evt-plat-1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "octocat",
        summary: "Scanned 3 repositories: 3480 XP (Level 8 — Platinum, 10 skills unlocked)",
        occurredAt: "2026-11-29T20:00:00Z",
      },
    ],
  },
  {
    key: "diamond",
    labelTr: "Diamond",
    levelRangeTr: "Lvl 9–10",
    accentDot: "bg-sky-400",
    snapshot: buildDemoSnapshot(
      "diamond",
      "octocat",
      ["GitUpskill", "event-mesh", "k8s-platform"],
      {
        "java-core": ev("GitUpskill", "backend/pom.xml", "POM_XML", 330, "Maven project targeting Java 21"),
        "spring-boot": ev("GitUpskill", "backend/pom.xml", "POM_XML", 380, "Spring Boot 3 with Actuator & Validation"),
        "api-security": ev("GitUpskill", "backend/pom.xml", "POM_XML", 370, "Spring Security + Rate Limiting + OAuth"),
        typescript: ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 300, "Strict TypeScript contracts"),
        react: ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 330, "React 19 interactive DAG UI"),
        nextjs: ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 370, "Next.js 15 App Router + @resvg/resvg-js"),
        "tailwind-css": ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 290, "Tailwind CSS + Lucide token craft"),
        postgresql: ev("GitUpskill", "backend/pom.xml", "POM_XML", 320, "PostgreSQL + Spring Data JPA"),
        mongodb: ev("GitUpskill", "backend/pom.xml", "POM_XML", 310, "MongoDB DAG snapshot store"),
        "apache-kafka": ev("event-mesh", "pom.xml", "POM_XML", 390, "Apache Kafka KRaft streaming"),
        docker: ev("GitUpskill", "backend/Dockerfile", "DOCKERFILE", 350, "Multi-stage non-root Dockerfile"),
        kubernetes: ev("k8s-platform", "infra/k8s/hpa.yaml", "KUBERNETES_MANIFEST", 410, "Kubernetes Deployment + HPA + Probes"),
        "github-actions": ev("GitUpskill", ".github/workflows/ci.yml", "GITHUB_WORKFLOW", 310, "CI/CD pipeline with matrix builds"),
        "automated-testing": ev("GitUpskill", "backend/pom.xml", "POM_XML", 320, "JUnit 5 + EmbeddedKafka + Testcontainers"),
      }
    ),
    activities: [
      {
        eventId: "demo-evt-dia-2",
        eventType: "USER_LEVELED_UP",
        canonicalUsername: "octocat",
        summary: "Evolved from Platinum to Diamond (Level 8 -> 10, 4780 XP)",
        occurredAt: "2026-11-29T20:00:02Z",
      },
      {
        eventId: "demo-evt-dia-1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "octocat",
        summary: "Scanned 3 repositories: 4780 XP (Level 10 — Diamond, 14 skills unlocked)",
        occurredAt: "2026-11-29T20:00:00Z",
      },
    ],
  },
  {
    key: "grand-architect",
    labelTr: "Grand Architect",
    levelRangeTr: "Lvl 11+",
    accentDot: "bg-purple-400",
    snapshot: buildDemoSnapshot(
      "grand-architect",
      "octocat",
      ["GitUpskill", "event-mesh-platform", "cloud-infra-modules"],
      {
        "java-core": ev("GitUpskill", "backend/pom.xml", "POM_XML", 390, "Maven project targeting Java 21"),
        "spring-boot": ev("GitUpskill", "backend/pom.xml", "POM_XML", 460, "Spring Boot 3 with Actuator & Validation"),
        "api-security": ev("GitUpskill", "backend/pom.xml", "POM_XML", 460, "Stateless HS256 JWT + Rate Limiting + OAuth"),
        "nodejs-backend": ev("event-mesh-platform", "package.json", "PACKAGE_JSON", 340, "Typed Node.js gateway service"),
        typescript: ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 370, "Strict TypeScript contracts"),
        react: ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 420, "React 19 interactive DAG UI"),
        nextjs: ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 480, "Next.js 15 App Router + @resvg/resvg-js"),
        "tailwind-css": ev("GitUpskill", "frontend/package.json", "PACKAGE_JSON", 370, "Tailwind CSS tokenized design system"),
        postgresql: ev("GitUpskill", "backend/pom.xml", "POM_XML", 400, "PostgreSQL + Spring Data JPA"),
        mongodb: ev("GitUpskill", "backend/pom.xml", "POM_XML", 390, "MongoDB DAG snapshot documents"),
        "apache-kafka": ev("event-mesh-platform", "pom.xml", "POM_XML", 500, "Apache Kafka KRaft streaming & idempotency"),
        docker: ev("GitUpskill", "backend/Dockerfile", "DOCKERFILE", 450, "Hardened multi-stage non-root Dockerfile"),
        kubernetes: ev("GitUpskill", "infra/k8s/hpa.yaml", "KUBERNETES_MANIFEST", 550, "Kubernetes Deployment + HPA + Probes + SecurityContext"),
        terraform: ev("cloud-infra-modules", "infra/terraform/versions.tf", "TERRAFORM", 490, "Pinned Terraform IaC with validation"),
        "aws-cloud": ev("GitUpskill", "infra/terraform/s3.tf", "TERRAFORM", 530, "Hardened AWS S3 Public Access Block + SSE + IAM"),
        "github-actions": ev("GitUpskill", ".github/workflows/ci.yml", "GITHUB_WORKFLOW", 400, "CI/CD + GHCR container release pipeline"),
        "automated-testing": ev("GitUpskill", "backend/pom.xml", "POM_XML", 460, "JUnit 5 + EmbeddedKafka + Testcontainers suites"),
      }
    ),
    activities: [
      {
        eventId: "demo-evt-ga-3",
        eventType: "CARD_ASSET_READY",
        canonicalUsername: "octocat",
        summary: "Holographic card asset stored (image/png, 52180 bytes)",
        occurredAt: "2026-11-29T20:00:05Z",
      },
      {
        eventId: "demo-evt-ga-2",
        eventType: "USER_LEVELED_UP",
        canonicalUsername: "octocat",
        summary: "Evolved from Diamond to Grand Architect (Level 10 -> 12, 7460 XP)",
        occurredAt: "2026-11-29T20:00:02Z",
      },
      {
        eventId: "demo-evt-ga-1",
        eventType: "SCAN_COMPLETED",
        canonicalUsername: "octocat",
        summary: "Scanned 3 repositories: 7460 XP (Level 12 — Grand Architect, 17 skills unlocked)",
        occurredAt: "2026-11-29T20:00:00Z",
      },
    ],
  },
];

const DEMO_LEADERBOARD_HANDLES: Record<DemoPresetKey, string> = {
  "grand-architect": "octocat",
  diamond: "torvalds",
  platinum: "gaearon",
  gold: "sindresorhus",
  silver: "addyosmani",
  bronze: "tj",
};

export function findDemoPreset(key?: string | null): DemoPresetOption | undefined {
  if (!key) return undefined;
  const normalized = key.trim().toLowerCase();
  return DEMO_PRESETS.find((p) => p.key === normalized);
}

export function findDemoPresetByLeaderboardHandle(
  handle?: string | null
): DemoPresetOption | undefined {
  if (!handle) return undefined;
  const normalized = handle.trim().toLowerCase();
  return DEMO_PRESETS.find(
    (p) =>
      p.key === normalized ||
      DEMO_LEADERBOARD_HANDLES[p.key].toLowerCase() === normalized
  );
}

export function buildDemoLeaderboard(params: {
  rank?: CharacterRankCode | "ALL";
  q?: string;
  page?: number;
  size?: number;
} = {}): LeaderboardResponse {
  const safePage = Math.max(0, params.page ?? 0);
  const safeSize = Math.max(1, Math.min(50, params.size ?? 20));
  const normalizedSearch = params.q?.trim().replace(/^@/, "").toLowerCase() || "";

  const allEntries = DEMO_PRESETS.map((preset) => {
    const handle = DEMO_LEADERBOARD_HANDLES[preset.key];
    const snap = preset.snapshot;
    return {
      githubUsername: handle,
      canonicalUsername: handle.toLowerCase(),
      totalXp: snap.totalXp,
      level: snap.level,
      characterRank: snap.characterRank,
      unlockedNodesCount: snap.unlockedNodesCount,
      totalNodesCount: snap.totalNodesCount,
      scannedReposCount: snap.scannedRepositories.length,
      lastScannedAt: snap.scannedAt,
    };
  })
    .filter((item) => item.totalXp > 0)
    .filter(
      (item) => !params.rank || params.rank === "ALL" || item.characterRank.code === params.rank
    )
    .filter(
      (item) =>
        !normalizedSearch || item.canonicalUsername.includes(normalizedSearch)
    )
    .sort((a, b) => {
      if (b.totalXp !== a.totalXp) return b.totalXp - a.totalXp;
      if (b.level !== a.level) return b.level - a.level;
      if (b.unlockedNodesCount !== a.unlockedNodesCount) {
        return b.unlockedNodesCount - a.unlockedNodesCount;
      }
      const timeDiff =
        new Date(a.lastScannedAt).getTime() - new Date(b.lastScannedAt).getTime();
      if (timeDiff !== 0) return timeDiff;
      return a.canonicalUsername.localeCompare(b.canonicalUsername);
    });

  const totalCount = allEntries.length;
  const start = safePage * safeSize;
  const slice = allEntries.slice(start, start + safeSize);

  const entries: LeaderboardEntry[] = slice.map((item, idx) => ({
    rankPosition: start + idx + 1,
    ...item,
  }));

  return {
    entries,
    totalCount,
    page: safePage,
    size: safeSize,
    hasNext: start + slice.length < totalCount,
    myEntry: null,
  };
}

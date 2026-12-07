# GitUpskill

[![License: MIT](https://img.shields.io/badge/License-MIT-zinc.svg)](./LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](./backend/pom.xml)
[![Spring Boot 3.4](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F.svg)](./backend/pom.xml)
[![Next.js 15](https://img.shields.io/badge/Next.js-15-black.svg)](./frontend/package.json)
[![Kafka KRaft](https://img.shields.io/badge/Apache%20Kafka-KRaft-231F20.svg)](./infra/docker-compose.yml)

**GitUpskill**, yetkinlik haritalarını, teknoloji yollarını ve öğrenme düğümlerini (nodes) etkileşimli graf yapıları üzerinde modelleyen, olay güdümlü (event-driven) ve bulut-yerel (cloud-native) açık kaynaklı bir platformdur.

---

## Sistem Mimarisi

GitUpskill; ilişkisel tutarlılık için **PostgreSQL**, esnek yönlü çevrimsiz graf (DAG) ve içerik dokümanları için **MongoDB**, asenkron olay akışları için **Apache Kafka (KRaft)** ve güvenli medya/dosya yönetimi için **AWS S3 (yerelde LocalStack)** kullanan çoklu veri katmanı (polyglot persistence) mimarisi üzerine inşa edilmiştir.

```mermaid
flowchart TB
    subgraph ClientLayer["Istemci Katmani"]
        Browser["Web Istemcisi (Tarayici)"]
    end

    subgraph AppLayer["Uygulama Katmani"]
        Frontend["Next.js 15 App Router (TypeScript, Tailwind, shadcn/ui)"]
        Backend["Spring Boot 3 API (Java 21)"]
    end

    subgraph DataEventLayer["Veri, Olay ve Depolama Katmani"]
        Postgres[("PostgreSQL 16 (Kullanici, Yetki, Ilerleme)")]
        Mongo[("MongoDB 7 (GitUpskill DAG ve Dokumanlar)")]
        Kafka[["Apache Kafka KRaft (Domain Event Akisi)"]]
        S3[("AWS S3 / LocalStack (Medya ve Dosyalar)")]
    end

    subgraph CloudInfra["Bulut ve Orkestrasyon (/infra)"]
        K8s["Kubernetes (Deployment, Service, HPA)"]
        TF["Terraform (En Az Yetkili IAM ve Sifreli S3)"]
    end

    Browser -->|HTTPS| Frontend
    Frontend -->|REST / JSON| Backend
    Browser -.->|Presigned PUT / GET| S3
    Backend -->|Spring Data JPA| Postgres
    Backend -->|Spring Data MongoDB| Mongo
    Backend <-->|Publish / Consume| Kafka
    Backend -->|AWS SDK v2 Presigner| S3
    K8s -.->|Orkestrasyon| AppLayer
    TF -.->|Altyapi Kodlamasi| S3
```

---

## ⚡ 60 Saniyede Docker Kurulumu

Yerel geliştirme altyapısını (PostgreSQL, MongoDB, ZooKeeper gerektirmeyen Kafka KRaft ve otomatik bucket oluşturan LocalStack S3) tek komutla ayağa kaldırın:

```bash
# 1. Ortam değişkenleri şablonunu kopyalayın
cp .env.example .env

# 2. Tüm altyapı servislerini arka planda başlatın
docker compose -f infra/docker-compose.yml up -d

# 3. Servislerin sağlık (healthy) durumunu doğrulayın
docker compose -f infra/docker-compose.yml ps
```

### Ayağa Kalkan Yerel Servisler

| Servis | Konteyner | Port | Açıklama |
| :--- | :--- | :--- | :--- |
| **PostgreSQL 16** | `gitupskill-postgres` | `localhost:5432` | İlişkisel veri tabanı (`gitupskill`) |
| **MongoDB 7** | `gitupskill-mongodb` | `localhost:27017` | Ağaç/düğüm doküman veri tabanı |
| **Apache Kafka 3.8** | `gitupskill-kafka` | `localhost:9092` | KRaft modunda olay akış sunucusu |
| **LocalStack S3** | `gitupskill-localstack` | `localhost:4566` | `gitupskill-assets` bucket hazır S3 emülatörü |

---

## Monorepo Dizin Yapısı

```text
GitUpskill/
├── .agent/rules/      # Tasarım mühendisliği, erişilebilirlik, API güvenliği ve S3 kuralları
├── backend/           # Java 21 + Spring Boot 3.4 (Web, JPA, MongoDB, Kafka, AWS SDK v2, Testcontainers)
├── frontend/          # Next.js 15 (App Router), TypeScript, Tailwind CSS, shadcn/ui, Geist/Space Grotesk/JetBrains Mono
├── infra/
│   ├── docker-compose.yml   # Tek komutluk yerel altyapı orkestrasyonu
│   ├── localstack/          # LocalStack S3 başlangıç (init) betikleri
│   ├── k8s/                 # Kubernetes Namespace, ConfigMap, Deployment, Service ve HPA taslakları
│   └── terraform/           # AWS S3 (Public Access Block, SSE, TLS zorunluluğu) ve en az yetkili IAM taslakları
├── .env.example       # Örnek ortam değişkenleri
├── AGENTS.md          # Geliştirme standartları ve Git akışı indeksi
└── LICENSE            # MIT Lisansı
```

---

## Yerel Uygulama Geliştirme

### Backend (`/backend`)

```bash
cd backend
./mvnw spring-boot:run
# Testleri çalıştırmak için:
./mvnw clean test
```

### Frontend (`/frontend`)

```bash
cd frontend
npm install
npm run dev
# Lint ve üretim derlemesi kontrolü:
npm run lint && npm run build
```

---

## Mühendislik Standartları ve Katkı Akışı

1. Her yeni özellik `main` dalından ayrılan izole bir dalda (`feat/*`, `fix/*`, `chore/*`) geliştirilir.
2. Commit öncesi backend testleri (`./mvnw clean test`) ve frontend kontrolleri (`npm run lint && npm run build`) çalıştırılır.
3. `.agent/rules/` dizinindeki erişilebilirlik (WCAG 2.2), mikro-etkileşim (`emil-design-eng`, `better-ui`, `anti-ui-slop`), API güvenliği (`api-security-best-practices`) ve bulut depolama (`aws-s3`) kuralları tüm fazlarda bağlayıcıdır.

---

## Yol Haritası

Tüm 6 faz tamamlanmıştır. Detaylı faz tanımları için [docs/ROADMAP.md](./docs/ROADMAP.md) dokümanını inceleyin:

- **Faz 0 & Faz 1 (✅ Tamamlandı):** Skill/kural entegrasyonu, monorepo iskeleti ve Docker/K8s/Terraform altyapısı.
- **Faz 2 (✅ Tamamlandı):** Oturumsuz `githubUsername` ana akışı, opsiyonel GitHub OAuth, IP/kullanıcı bazlı Rate Limiting ve katı girdi validasyonu.
- **Faz 3 (✅ Tamamlandı):** `pom.xml`, `package.json`, `Dockerfile`, `k8s`, `.github/workflows` ve `*.tf` dosyalarını ayrıştıran **Repo Scanner & Parser Engine**, XP/seviye hesaplaması ve kilitli düğümler için **Boss Quest** üreticisi.
- **Faz 4 (✅ Tamamlandı):** Apache Kafka olay akışı ve AWS S3 / LocalStack Presigned URL depolama hattı.
- **Faz 5 (✅ Tamamlandı):** İnteraktif Skill Tree, gerçek GitHub avatarlı 6 aşamalı çerçeve evrimi kartı (`Bronze -> Silver -> Gold -> Platinum -> Diamond -> Grand Architect`), `@resvg/resvg-js` base64 avatarlı SVG->PNG üretimi (`/api/card/[username]`), **GitHub README embed kodu** ve 6 aşamalı kurulumsuz **Demo Modu**.
- **Faz 6 (✅ Tamamlandı):** GitHub Actions CI/CD, Micrometer domain metrikleri, [CONTRIBUTING.md](./CONTRIBUTING.md) ve [SECURITY.md](./SECURITY.md).

---

## Lisans

Bu proje [MIT Lisansı](./LICENSE) altında lisanslanmıştır. © 2026 Oğuzhan Şahin.

# TechTree — Proje Yol Haritası (Roadmap)

Bu doküman, **TechTree** açık kaynak projesinin faz bazlı geliştirme kapsamını, mimari kararlarını ve kalite kapılarını tanımlar.

---

## Faz Özeti

| Faz | Başlık | Durum | Branch | Öne Çıkan Çıktılar |
| :--- | :--- | :--- | :--- | :--- |
| **Faz 0** | Planlama & Skill Entegrasyonu | ✅ Tamamlandı | `main` | `.agent/rules/` kural seti (`emil-design-eng`, `anti-ui-slop`, `better-ui`, `better-accessibility`, `api-security-best-practices`, `aws-s3`) ve `AGENTS.md` |
| **Faz 1** | Temel İskelet & Altyapı | ✅ Tamamlandı | `main` | Java 21 + Spring Boot 3 `/backend`, Next.js 15 `/frontend`, Docker Compose (PostgreSQL, MongoDB, Kafka KRaft, LocalStack S3), K8s ve Terraform |
| **Faz 2** | Public Güvenlik, Rate Limiting & Opsiyonel GitHub OAuth | ✅ Tamamlandı | `feat/phase-2-auth-security` | Oturumsuz `githubUsername` ana akışı, opsiyonel GitHub OAuth, IPv4/IPv6 + kullanıcı bazlı Rate Limiting, katı girdi doğrulama ve güvenlik başlıkları |
| **Faz 3** | Çekirdek Domain & Repo Tarayıcı Motoru | ✅ Tamamlandı | `feat/phase-3-repo-scanner-engine` | `pom.xml`, `package.json`, `Dockerfile`, `k8s`, `.github/workflows`, `*.tf` ayrıştıran **Repo Scanner & Parser Engine**, XP/seviye hesaplaması ve kilitli düğümler için **Boss Quest** üreticisi |
| **Faz 4** | Event-Driven Akış & S3 Depolama | ✅ Tamamlandı | `feat/phase-4-kafka-s3-pipeline` | Apache Kafka domain event'leri (tarama tamamlandı, XP kazanıldı, seviye atlandı) ve AWS S3 / LocalStack Presigned URL akışı |
| **Faz 5** | İnteraktif Skill Tree & 3D Holografik Kart | ✅ Tamamlandı | `feat/phase-5-interactive-ui-card` | Etkileşimli Skill Tree haritası, seviye atladıkça RPG karakteri evrimleşen (`Çırak -> Battlemage -> Grand Architect`) **3D holografik kart**, `@resvg/resvg-js` SVG->PNG üretimi, **GitHub README embed kodu** ve kurulumsuz **Demo Modu** |
| **Faz 6** | Gözlemlenebilirlik, CI/CD & Yayın | ✅ Tamamlandı | `chore/phase-6-ci-observability` | GitHub Actions CI/CD, Micrometer/Actuator domain metrikleri, K8s/Terraform doğrulama ve topluluk katkı rehberi |

---

## Netleştirilmiş Faz Kapsamları

### Faz 2 — Public Güvenlik, Rate Limiting & Opsiyonel GitHub OAuth
- **Oturumsuz Ana Akış:** Kullanıcılar giriş yapmadan yalnızca `githubUsername` girerek tüm temel tarama ve profil analiz akışını başlatabilir.
- **Opsiyonel GitHub OAuth:** Ağır bir RBAC katmanı kurulmaz. GitHub OAuth tamamen isteğe bağlıdır; bağlanan kullanıcılar doğrulanmış oturum üzerinden yükseltilmiş rate-limit kotası ve opsiyonel yüksek GitHub API limitinden yararlanır.
- **API Güvenliği (`api-security-best-practices`):**
  - Katı `githubUsername` doğrulama ve kanonikal ayrıştırma (`parse once`).
  - Bilinmeyen JSON alanlarının reddi (`fail-on-unknown-properties`), istek gövde boyut limiti ve sanitize RFC 7807 `ProblemDetail` hata yanıtları.
  - Güvenilen proxy allowlist destekli IPv4/IPv6 (`/64` subnet-aware) + doğrulanmış kullanıcı + hedef kullanıcı adı bazlı atomik token-bucket Rate Limiting ve doğru `Retry-After` başlığı.
  - Sabit `HS256` algılamalı, `iss`/`aud`/`jti` kontrollü ve sunucu taraflı iptal (revocation) destekli `HttpOnly` oturum çerezi.

### Faz 3 — Çekirdek Domain & Repo Tarayıcı Motoru
- **Repo Scanner & Parser Engine:** Kullanıcının herkese açık GitHub repolarındaki `pom.xml`, `package.json`, `Dockerfile`, Kubernetes manifestleri (`k8s`), `.github/workflows/*.yml` ve `*.tf` dosyalarını tarayıp teknoloji sinyallerine dönüştürür.
- **XP & Seviye Motoru:** Tespit edilen teknoloji yığınlarına, mimari derinliğe ve çeşitliliğe göre düğüm (node) kilit açma, XP ve genel geliştirici seviyesi hesaplar.
- **Boss Quest Üreticisi:** Henüz açılmamış (kilitli) yetkinlik düğümleri için uygulanabilir, teknik proje görevleri (**Boss Quest**) üretir.
- **Veri Katmanı:** PostgreSQL (profil/XP özetleri, tarama kayıtları) + MongoDB (ağaç DAG ve düğüm dökümanları) + Testcontainers entegrasyon testleri.

### Faz 5 — İnteraktif UI, 3D Holografik Kart & Embed Ekosistemi
- **Etkileşimli Skill Tree Haritası:** WCAG 2.2 erişilebilir, klavye ile gezilebilir, `emil-design-eng` ve `better-ui` ilkelerine sadık teknoloji ağacı arayüzü.
- **3D Holografik Geliştirici Kartı:** Geliştiricinin seviyesine göre merkezdeki RPG karakteri evrimleşir: **Çırak -> Battlemage -> Grand Architect**.
- **SVG -> PNG Üretimi (`@resvg/resvg-js`) & GitHub README Embed:** Kartlar sunucu tarafında yüksek çözünürlüklü PNG/SVG olarak render edilir ve tek tıkla kopyalanabilir GitHub README embed kodu sunulur.
- **Kurulumsuz Demo Modu:** Herhangi bir GitHub hesabı veya API çağrısı gerektirmeden tüm etkileşimleri ve kart evrimlerini anında deneyimleme imkânı.

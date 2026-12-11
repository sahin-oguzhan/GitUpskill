# GitUpskill — Proje Yol Haritası (Roadmap)

Bu doküman, **GitUpskill** açık kaynak projesinin faz bazlı geliştirme kapsamını, mimari kararlarını ve kalite kapılarını tanımlar.

---

## Faz Özeti

| Faz | Başlık | Durum | Branch | Öne Çıkan Çıktılar |
| :--- | :--- | :--- | :--- | :--- |
| **Faz 0** | Planlama & Skill Entegrasyonu | ✅ Tamamlandı | `main` | `.agent/rules/` kural seti (`emil-design-eng`, `anti-ui-slop`, `better-ui`, `better-accessibility`, `api-security-best-practices`, `aws-s3`) ve `AGENTS.md` |
| **Faz 1** | Temel İskelet & Altyapı | ✅ Tamamlandı | `main` | Java 21 + Spring Boot 3 `/backend`, Next.js 16 `/frontend`, Docker Compose (PostgreSQL, Kafka KRaft, LocalStack S3), K8s ve Terraform |
| **Faz 2** | Public Güvenlik, Rate Limiting & Opsiyonel GitHub OAuth | ✅ Tamamlandı | `feat/phase-2-auth-security` | Oturumsuz `githubUsername` ana akışı, opsiyonel GitHub OAuth, IPv4/IPv6 + kullanıcı bazlı Rate Limiting, katı girdi doğrulama ve güvenlik başlıkları |
| **Faz 3** | Çekirdek Domain & Repo Tarayıcı Motoru | ✅ Tamamlandı | `feat/phase-3-repo-scanner-engine` | `pom.xml`, `package.json`, `Dockerfile`, `k8s`, `.github/workflows`, `*.tf` ayrıştıran **Repo Scanner & Parser Engine**, XP/seviye hesaplaması ve kilitli düğümler için **Boss Quest** üreticisi |
| **Faz 4** | Event-Driven Akış & S3 Depolama | ✅ Tamamlandı | `feat/phase-4-kafka-s3-pipeline` | Apache Kafka domain event'leri (tarama tamamlandı, XP kazanıldı, seviye atlandı) ve AWS S3 / LocalStack Presigned URL akışı |
| **Faz 5** | İnteraktif Skill Tree & 6 Aşamalı Çerçeve Kartı | ✅ Tamamlandı | `feat/rank-border-cards` | Etkileşimli Skill Tree haritası, gerçek GitHub avatarı + 6 aşamalı çerçeve evrimi (`Bronze -> Silver -> Gold -> Platinum -> Diamond -> Grand Architect`), `@resvg/resvg-js` base64 avatarlı PNG üretimi, **GitHub README embed kodu** ve 6 aşamalı kurulumsuz **Demo Modu** |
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
- **Veri Katmanı:** PostgreSQL (indeksli `scan_profiles` liderlik tablosu + kullanıcı başına tek satır `UPSERT` edilen `tech_tree_snapshots` DAG JSON deposu) + Testcontainers entegrasyon testleri.

### Faz 5 — İnteraktif UI, 6 Aşamalı Çerçeve Kartı & Embed Ekosistemi
- **Etkileşimli Skill Tree Haritası:** WCAG 2.2 erişilebilir, klavye ile gezilebilir, `emil-design-eng` ve `better-ui` ilkelerine sadık teknoloji ağacı arayüzü.
- **Gerçek GitHub Avatarlı 6 Aşamalı Koleksiyon Kartı:** Tek tip koleksiyon kartı düzeni üzerinde kullanıcının gerçek GitHub profil fotoğrafı ve 6 aşamalı LoL tarzı çerçeve evrimi: **Bronze (L1–2) -> Silver (L3–4) -> Gold (L5–6) -> Platinum (L7–8) -> Diamond (L9–10) -> Grand Architect (L11+)**.
- **SVG -> PNG Üretimi (`@resvg/resvg-js`) & GitHub README Embed:** Kartlar sunucu tarafında kullanıcının GitHub avatarı base64 olarak gömülüp (başarısızlıkta baş harf monogramı fallback'iyle) yüksek çözünürlüklü PNG/SVG olarak render edilir ve tek tıkla kopyalanabilir GitHub README embed kodu sunulur.
- **6 Aşamalı Kurulumsuz Demo Modu:** Herhangi bir GitHub hesabı veya backend kurulumu gerektirmeden 6 çerçeve aşamasının tamamını anında önizleme imkânı.

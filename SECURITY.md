# Güvenlik Politikası (Security Policy)

## Desteklenen Sürümler

| Sürüm | Destek Durumu |
| :--- | :--- |
| `main` (güncel) | ✅ Aktif destekleniyor |

## Güvenlik Mimarisi Özeti

GitUpskill, varsayılan olarak oturumsuz (`PUBLIC_ONLY`) çalışır ve aşağıdaki koruma katmanlarını uygular:
- **Girdi Doğrulama:** Resmi GitHub kullanıcı adı kuralları (`parse once`), bilinmeyen JSON alanlarının reddi (`fail-on-unknown-properties`), istek gövde boyutu sınırı (`413`) ve XXE korumalı XML ayrıştırma (`PomXmlParser`).
- **Rate Limiting:** Güvenilen proxy allowlist destekli IPv4/IPv6 (`/64` alt ağ normalizasyonlu), doğrulanmış kullanıcı ve hedef kullanıcı adı bazlı atomik token-bucket kota kontrolü.
- **Opsiyonel GitHub OAuth:** Sabit `HS256` JWT doğrulaması, CSRF `state` çerezi, `HttpOnly; SameSite=Lax` oturum çerezi, sunucu taraflı `jti` iptali ve istemciye hiç sızdırılmayan GitHub API token depolaması.
- **AWS S3 / LocalStack:** Public Access Block (4 bayrak açık), SSE-S3 şifreleme, yalnızca TLS zorunluluğu ve süreli SigV4 Presigned URL'ler (`Cache-Control: no-store`).

## Güvenlik Açığı Bildirimi

Bir güvenlik açığı tespit ederseniz lütfen herkese açık GitHub Issue açmayın. Bunun yerine:
1. Depodaki **GitHub Security Advisories (Private Vulnerability Reporting)** üzerinden gizli bildirim gönderin.
2. Tekrarlama adımlarını, etkilenen bileşeni (`/backend`, `/frontend`, `/infra`) ve olası etki analizini paylaşın.
3. Bildirimler en kısa sürede incelenip düzeltme yayınlanana kadar koordineli biçimde gizli tutulacaktır.

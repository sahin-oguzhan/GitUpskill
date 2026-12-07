# GitUpskill'ye Katkı Rehberi (Contributing Guide)

**GitUpskill** açık kaynak projesine katkıda bulunmak istediğiniz için teşekkürler!

## Geliştirme Akışı

1. `main` dalından özellik/düzeltme kapsamına uygun izole bir branch oluşturun:
   - Yeni özellik: `feat/<ozellik-adi>`
   - Hata düzeltme: `fix/<hata-adi>`
   - Altyapı/bakım: `chore/<gorev-adi>`
2. Değişikliklerinizi yaparken [.agent/rules/](./.agent/rules/) dizinindeki standartlara uyun:
   - **Frontend & Tasarım:** `emil-design-eng.md`, `anti-ui-slop.md`, `better-ui.md`, `better-accessibility.md` (WCAG 2.2 AA)
   - **Backend & API Güvenliği:** `api-security-best-practices.md`
   - **Bulut & S3 Depolama:** `aws-s3.md`
3. Commit öncesi tüm kalite kapılarını yerel olarak çalıştırın:
   ```bash
   # Backend (Java 21 + Maven Wrapper)
   cd backend && ./mvnw -B clean test

   # Frontend (TypeScript + ESLint + Next.js Production Build)
   cd frontend && npm run typecheck && npm run lint && npm run build

   # Infra (Docker Compose doğrulama)
   docker compose -f infra/docker-compose.yml config --quiet
   ```
4. Commit mesajlarınızda [Conventional Commits](https://www.conventionalcommits.org/) biçimini kullanın (`feat:`, `fix:`, `chore:`, `docs:`, `test:`, `refactor:`).
5. Pull Request açarken `.github/PULL_REQUEST_TEMPLATE.md` kontrol listesini doldurun.

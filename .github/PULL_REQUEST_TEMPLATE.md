## Özet
<!-- Bu PR hangi değişikliği yapıyor ve neden gerekli? -->

## Değişiklik Türü
- [ ] `feat`: Yeni özellik
- [ ] `fix`: Hata düzeltmesi
- [ ] `chore` / `docs` / `refactor`: Altyapı, dokümantasyon veya iyileştirme

## Kalite Kapısı Kontrol Listesi
- [ ] Backend: `cd backend && ./mvnw -B clean test` geçti
- [ ] Frontend: `cd frontend && npm run typecheck && npm run lint && npm run build` geçti
- [ ] Infra: `docker compose -f infra/docker-compose.yml config --quiet` geçti (altyapı değiştiyse)
- [ ] `.agent/rules/` güvenlik, erişilebilirlik (WCAG 2.2) ve tasarım standartlarına uyuldu

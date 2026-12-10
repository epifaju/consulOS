# Rapport E2E ConsulOS

Date : 2026-11-14

## Récapitulatif

| Indicateur | Valeur |
| --- | --- |
| Tests / projet | **82** |
| Chromium | **82/82** (~4,5 min) |
| Firefox | **82/82** (RDV 409 → boucle de créneaux) |
| WebKit | **82/82** (~14 min ; cookie via `Set-Cookie`) |
| mobile-chrome (Pixel 7) | **82/82** (nav mobile + toolbar agenda en grille + `clickStable`) |
| tablet (iPad) | **82/82** |
| `--repeat-each=3` chromium | **245/246** puis correctif admin e-mail → **3/3** vert |
| Vitest | **237/237** |
| Maven (`mvn test`) | **vert** (863 tests ; Redis embarqué partagé sur 6370) |
| Couverture `COVERAGE.md` | **100 %** des lignes testables (1 écart `[~]` remboursement) |
| Bugs app corrigés | E2E-001 → E2E-011 (`BUGS-FIXED.md`) |
| CI | `.github/workflows/e2e.yml` (smoke PR + nightly shards) |

## Par module

| Module | chromium | firefox | webkit | mobile | tablet |
| --- | --- | --- | --- | --- | --- |
| 01 Auth | vert | vert | vert | vert | vert |
| 02 Usagers | vert | vert | vert | vert | vert |
| 03 Dossiers | vert | vert | vert | vert | vert |
| 04 Rendez-vous | vert | vert | vert | vert | vert |
| 05 Documents | vert | vert | vert | vert | vert |
| 06 Encaissements | vert | vert | vert | vert | vert |
| 07 Dashboard | vert | vert | vert | vert | vert |
| 08 Administration | vert | vert | vert | vert | vert |
| 09 Audit | vert | vert | vert | vert | vert |
| 10 RBAC | vert | vert | vert | vert | vert |
| 11 Multi-tenant | vert | vert | vert | vert | vert |
| 12 Sécurité | vert | vert | vert | vert | vert |
| 13 Accessibilité | vert | vert | vert | vert | vert |
| 14 Responsive | vert | vert | vert | vert | vert |
| 15 i18n | vert | vert | vert | vert | vert |
| 16 Performance | vert | vert | vert | vert | vert |
| 17 Journeys | vert | vert | vert | vert | vert |

## Bugs d’application corrigés (aperçu)

- Sessions parallèles / StrictMode : refresh multi-session + grâce 30 s + mutex front
- Gardes UI alignées sur `RBAC_NAV`
- Logout révoque le cookie refresh
- En-têtes sécurité + 401 sans JWT
- Sanitize basename à l’upload
- Contraste accent / texte secondaire
- Sélecteur de langue FR/EN/PT
- Agenda mobile : CTA hors toolbar (plus d’interception sticky)
- Liste usagers : colonnes responsives + actions sticky

Détail : `e2e/BUGS-FIXED.md`. Décisions produit : `e2e/DECISIONS.md`.

## Dette / risques

- Remboursement (`REMBOURSE`) non exposé : hors périmètre MVP.
- HSTS non asserté en profil `dev`.
- Budget perf 5 s = Vite dev ; objectif PRD 2 s = build prod.
- `toHaveScreenshot` limité à Chromium (freeze WebKit/mobile/tablet) ; autres moteurs : overflow layout.
- (corrigé) Redis embarqué de test : un seul processus partagé via `TestRedisConfig` pour éviter les bind Windows sur 6370.

## Recommandations

1. Exécuter la suite sharded en CI (workflow `.github/workflows/e2e.yml`) sur les services compose.
2. Garder le port E2E **3011** (ou `PLAYWRIGHT_PORT`) tant que 3010 est partagé avec d’autres apps.
3. Ajouter J3–J5 journeys manquants au besoin (rejet, paiement partiel multi-rôles) en extension.

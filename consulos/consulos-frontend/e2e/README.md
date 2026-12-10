# Tests E2E ConsulOS

## Prérequis

- Docker : Postgres `5436`, Redis `6380`, MinIO `9002`
- API : `mvn spring-boot:run` profil `dev`, port `8082`
- Node 20+ dans `consulos-frontend`
- Navigateurs : `npx playwright install chromium firefox webkit`

Mot de passe de démo : `Admin1234!`  
Comptes : `admin@`, `superviseur@`, `agent@`, `caissier@`, `accueil@consulos.local` et les homologues `*@sen.consulos.local`.

## Lancer

```bash
npm run e2e:smoke
npm run e2e:chromium
npm run e2e
npm run e2e:headed
npm run e2e:ui
npm run e2e:report
```

`global-setup` amorce les utilisateurs manquants et les types de service SEN-FR. Chaque test crée ses propres usagers.

## Structure

- `tests/01-auth` … `17-journeys` : un comportement par test
- `pages/` : sélecteurs (Page Object). Les specs n’en contiennent pas
- `fixtures/` : session par rôle, client API, SQL, Mailpit
- Priorité : `getByRole` > `getByLabel` > `getByTestId` > `getByText`

Tags : `@smoke`, `@critical`, `@rbac`, `@security`, `@a11y`, `@slow`.

## Déboguer

```bash
npx playwright test -c e2e/playwright.config.ts tests/01-auth --project=chromium --workers=1
npx playwright show-trace e2e/test-results/**/trace.zip
```

Pas de `waitForTimeout`. Les IP de login sont uniques pour ne pas saturer le rate limit (5 / 15 min).

## Ajouter un test

1. Ajouter la ligne dans `COVERAGE.md`.
2. Étendre le page object si un nouvel écran est touché.
3. Créer les données dans le test (nom unique), pas dans un autre test.
4. Relancer le fichier, puis le module.

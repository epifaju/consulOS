# Corrections applicatives trouvées par les E2E

| ID | Module | Symptôme | Cause | Fichiers | Test |
| --- | --- | --- | --- | --- | --- |
| E2E-001 | Auth | Déconnexion réversible par rechargement | Le menu vidait Zustand sans révoquer le cookie refresh | `AppShell.tsx` | `01-auth/auth.spec.ts` |
| E2E-002 | RBAC | URL directe accessible hors rôle | Seuls administration, régional et le formulaire usager étaient gardés | `AppRouter.tsx` | `10-rbac/rbac-ui.spec.ts` |
| E2E-003 | i18n | Impossible de passer en EN/PT | `lng` figé à `fr`, pas de contrôle | `i18n.ts`, `AppShell.tsx`, catalogues `common` | `15-i18n/i18n.spec.ts` |
| E2E-004 | Auth | Lien de reset pointait vers le port 3000 | Défaut `consulos.mail.reset-url` | `application-dev.yml` | `01-auth/forgot-password.spec.ts` |
| E2E-005 | A11y | Boutons icône sans nom | Menu, semaines, actions usager | `AppShell.tsx`, `AgendaPage.tsx`, `UsagersPage.tsx` | `13-accessibility/a11y.spec.ts` |
| E2E-006 | Auth | Sessions parallèles se déconnectent | Un seul refresh token Redis par utilisateur (`rt:{userId}`) | `RefreshTokenService.java`, `AuthService.java` | fixtures de rôle |
| E2E-007 | Auth | Rechargement renvoie au login en dev | Deux `/auth/refresh` concurrents : le second présente un jeton déjà tourné et répond 401, puis l'intercepteur vide la session | `RefreshTokenService.java` (grâce 30 s), `refreshSession.ts`, `authBootstrap.ts`, `apiClient.ts` | navigation après login API |
| E2E-008 | Sécurité | Requête sans JWT répond 403, en-têtes absents | Pas d'`AuthenticationEntryPoint` 401 ni d'en-têtes explicites | `SecurityConfig.java` | `12-security/security.spec.ts` |
| E2E-009 | Documents | Nom `../../etc/passwd.pdf` affiché tel quel | Le nom d'origine n'était pas réduit au basename | `MinioStorageService.java`, `DocumentService.java` | `05-documents/documents.spec.ts` |
| E2E-010 | A11y | Contraste accent 3.96 et texte secondaire 4.48 | `--accent` / Tailwind `accent` #2E86C1 et `--muted-foreground` trop clairs | `globals.css`, `tailwind.config.ts` | `13-accessibility/a11y.spec.ts` |
| E2E-011 | Responsive | Clics « Nouveau RDV » / actions tableau bloqués sur mobile | Toolbar agenda + header sticky se chevauchent ; colonnes usagers trop larges | `AgendaPage.tsx`, `UsagersPage.tsx`, `e2e/helpers/click.ts` | mobile-chrome / tablet |

Les lignes sont confirmées quand la suite chromium correspondante est verte. Les échecs encore ouverts ne sont pas listés ici comme corrigés.

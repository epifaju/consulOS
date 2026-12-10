# ConsulOS — Revue sécurité MVP

Date : juin 2026 | Périmètre : Sprint 8 clôture MVP

---

## Synthèse

| Domaine | Statut | Action |
|---------|--------|--------|
| Auth JWT RS256 + refresh httpOnly | OK | — |
| `@PreAuthorize` sur endpoints | OK | Référence centralisée ajoutée |
| Isolation multi-tenant | OK | `organisation_id` filtré côté services |
| Secrets hors Git | OK | `.gitignore` + `scripts/generate-jwt-keys.ps1` |
| UI alignée sur rôles backend | OK | `rolePermissions.ts` + routes protégées |
| Catalogue permissions vs API | Écart documenté | Voir §2 |
| Rôles globaux (Vague B2) | Risque accepté | Voir §8 |
| Rate limiting login | OK | 5 req / 15 min |
| CORS dev | OK | `localhost` + `127.0.0.1` |
| Audit AOP | OK | Actions sensibles journalisées |

---

## 1. Matrice rôles × endpoints (référence)

Source de vérité code : `MvpRoleAuthorizationReference.java` + annotations `@PreAuthorize`.

| Rôle | Usagers écriture | Dossiers écriture | Caisse | Dashboard KPIs | Admin | Export RGPD |
|------|------------------|-------------------|--------|----------------|-------|-------------|
| ADMIN | oui | oui | oui | oui | oui | oui |
| SUPERVISEUR | non | validation | lecture | oui | non | oui |
| AGENT | oui | oui | création | non | non | oui |
| CAISSIER | lecture | lecture | oui | recettes | non | non |
| ACCUEIL | lecture | lecture | non | non | non | non |

---

## 2. Écarts identifiés (RolePermissionsCatalog legacy)

Le fichier `RolePermissionsCatalog.java` (Phase 1) est **incomplet** par rapport aux `@PreAuthorize` réels :

| Écart | Détail | Risque | Mitigation MVP |
|-------|--------|--------|----------------|
| CAISSIER lit usagers | API autorise `GET /usagers` | Faible — nécessaire pour caisse | Documenté |
| SUPERVISEUR sans `usagers:write` | Cohérent métier | Aucun | UI masque Modifier |
| ACCUEIL sur search usagers | API `/usagers/search` | Faible | OK pour accueil |
| Audit réservé ADMIN | API `/audit/*` | Aucun | Conforme |

**Recommandation Phase 2** : remplacer `RolePermissionsCatalog` par une matrice unique alimentant RBAC frontend + tests de non-régression.

---

## 3. Secrets & configuration

- Ne jamais committer : `.env`, `secrets/*.pem`, keystores SSL
- Génération clés : `.\scripts\generate-jwt-keys.ps1`
- Production : variables d'environnement + vault (pas de defaults `consulos_dev_pass`)
- JWT dev embarqué (`jwt-dev/`) : ignoré par Git, fallback classpath uniquement

---

## 4. Contrôles frontend

- Routes formulaire usager : `ROLE_AGENT`, `ROLE_ADMIN` uniquement
- Boutons Modifier / Supprimer / Nouvel usager : masqués selon rôle
- Toast **403 ACCESS_DENIED** : message explicite via intercepteur axios
- Token access en mémoire Zustand ; refresh en cookie httpOnly

---

## 5. Checklist pré-production

- [x] `SPRING_PROFILES_ACTIVE=prod` + TLS nginx (Spring `SSL_ENABLED=false` derrière reverse-proxy)
- [x] Mots de passe Docker / DB / Redis / MinIO uniques (`.env.prod` + `ProdSecretsStartupGuard`)
- [x] Rotation clés JWT + `JWT_*_KEY_PATH` (Docker secrets `/run/secrets/jwt_*`)
- [x] `show-sql: false`, logs INFO
- [ ] Revue OWASP ZAP ou équivalent sur `/api/v1` (à faire sur le pilote)
- [x] Vérifier `git log -- secrets/` vide (`.gitignore` `secrets/` + `*.pem`)
- [ ] Chiffrement au repos volumes Postgres / MinIO chez le fournisseur (voir §7)

---

## 6. Actions correctives livrées (cette revue)

1. `MvpRoleAuthorizationReference.java` — matrice documentée en code
2. `rolePermissions.ts` — alignement UI
3. `apiErrors.ts` + intercepteur — feedback 403 utilisateur
4. `.gitignore` renforcé + script clés JWT

---

## 7. Chiffrement au repos (Vague A — infra)

Pas de chiffrement applicatif inventé côté PostgreSQL (pas de TDE custom / pgcrypto obligatoire). Le pilote s’appuie sur le disque / volume chiffré du fournisseur + MinIO SSE-S3.

### 7.1 PostgreSQL — checklist volume / disque fournisseur

Avant mise en service pilote (OVH / Hetzner ou équivalent) :

- [ ] Choisir un volume ou disque **chiffré au repos** (option « encrypted » / LUKS managé du cloud)
- [ ] Monter ce volume sous le chemin Docker des données Postgres (`postgres_data` → `/var/lib/postgresql/data`)
- [ ] Confirmer dans le panneau fournisseur que le chiffrement est **actif** sur le volume attaché (pas seulement sur le snapshot)
- [ ] Sauvegardes `pg_dump` / snapshots : stocker sur un bucket ou volume **également chiffré** ; accès restreint
- [ ] Documenter qui détient les clés (fournisseur managé vs clé client) et la procédure de rotation / perte de clé
- [ ] Ne pas activer un chiffrement colonne-par-colonne applicatif dans cette vague

### 7.2 MinIO — bucket `consulos-docs` + SSE-S3

| Variable | Service | Rôle |
|----------|---------|------|
| `MINIO_BUCKET` | backend | Nom du bucket (`consulos-docs` par défaut prod) |
| `MINIO_SSE_ENABLED` | backend | Flag config `consulos.minio.sse-enabled` (prod Compose : `true`) |
| `MINIO_KMS_SECRET_KEY` | minio | Optionnel — SSE-S3 auto MinIO (`alias:base64-32octets`) ; **ne pas** injecter une valeur vide |
| `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY` | minio + backend | Identifiants (uniques en prod, jamais commités) |

- Compose : label `consulos.minio.bucket` ; backend prod reçoit `MINIO_BUCKET` + `MINIO_SSE_ENABLED`.
- Pour activer l’auto-encrypt MinIO : décommenter / ajouter `MINIO_KMS_SECRET_KEY` dans `.env.prod` **et** la ligne correspondante sous `services.minio.environment` (valeur non vide uniquement).
- Ne jamais committer la valeur de `MINIO_KMS_SECRET_KEY`.

### 7.3 Nginx — TLS transit

- `nginx/nginx.conf` : `ssl_protocols TLSv1.2 TLSv1.3` (pas de TLS 1.0/1.1 ; pas de TLS1.3-only en Vague A).

---

## 8. Vague B2 — rôles globaux (risque accepté)

Conforme PRD V2 : la table `roles` est **globale** (sans `organisation_id`).

| Point | Détail |
|-------|--------|
| Surface | `PUT /admin/roles/{id}` — tout `ROLE_ADMIN` d’une org peut modifier un rôle |
| Impact | Affichage / catalogue permissions partagé → visible pour **toutes** les orgs |
| JWT / API | `@PreAuthorize(hasRole…)` **n’utilise pas** le JSONB `permissions` ; **aucune élévation API** aujourd’hui |
| Interdit | Brancher `hasAuthority(…)` sur les permissions DB **sans** isolation tenant ou super-admin plateforme |

Risque accepté tant que les permissions JSONB restent purement déclaratives (UI / catalogue), pas branchées sur l’autorisation API.

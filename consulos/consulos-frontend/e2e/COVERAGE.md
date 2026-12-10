# Couverture E2E ConsulOS

Légende : `[x]` couvert par un test qui passe sur chromium, `[ ]` encore ouvert, `[~]` écart documenté dans `DECISIONS.md`.

Ports réels : front `127.0.0.1:3011` (3010 occupé localement), API `127.0.0.1:8082`, Postgres `5436`, Redis `6380`, MinIO `9002`, Mailpit `8026`.

Dernière validation chromium : **82/82** verts (~4,5 min, workers 2).

## 01 Auth
- [x] Login OK des 5 rôles et redirection (admin → /administration, caissier → /caisse, autres → /)
- [x] Mauvais mot de passe et e-mail inconnu : même message
- [x] E-mail invalide et champs trop courts
- [x] Compte inactif
- [x] Rate limit 6e tentative 429 puis déblocage Redis
- [x] Refresh silencieux après 401
- [x] Refresh refusé → /login
- [x] Logout, cookie effacé, retour arrière
- [x] returnUrl
- [x] Cookie httpOnly SameSite=Strict, jeton absent du web storage
- [x] Mot de passe oublié → e-mail → reset → nouveau login
- [x] Jeton de reset réutilisé refusé
- [x] Forgot-password ne révèle pas l’existence du compte

## 02 Usagers
- [x] Création minimale et numéro `GNB-YYYY-NNNNN`
- [x] Validation e-mail
- [x] Recherche, casse, aucun résultat
- [x] Détail 4 onglets et édition persistée
- [x] Soft delete admin + `actif=false`
- [x] ACCUEIL / CAISSIER sans création
- [x] Alerte doublon et ignorer

## 03 Dossiers
- [x] Stepper et référence `DOS-YYYY-NNNNN`
- [x] SOUMIS → EN_REVUE → VALIDE (superviseur)
- [x] AGENT ne peut pas VALIDER / REJETER
- [x] Motif obligatoire INCOMPLET et REJETE
- [x] CLOTURE sans nouvelle transition
- [x] Commentaire
- [x] Liste

## 04 Rendez-vous
- [x] Navigation de semaine
- [x] Modale de création
- [x] PRESENT puis transition incohérente refusée
- [x] CAISSIER interdit

## 05 Documents
- [x] Upload PDF sur un dossier
- [x] Refus exe et > 10 Mo
- [x] Liste / ACCUEIL interdit
- [x] Nom de fichier traversal

## 06 Encaissements
- [x] DU → PARTIEL → PAYE, trop-perçu refusé
- [x] PDF `%PDF` et texte
- [x] EXONERE et montant 0 refusé
- [x] Journal vs SQL
- [x] AGENT interdit sur /caisse
- [~] Remboursement : aucun endpoint ni bouton (voir DECISIONS)

## 07 Dashboard
- [x] KPI superviseur
- [x] Vue limitée agent
- [x] Erreur API 500 ne casse pas la page

## 08 Administration
- [x] Agents, rôles lecture seule, paramètres
- [x] Création agent + e-mail
- [x] Non-admin interdit
- [x] Compte inactif

## 09 Audit
- [x] DOSSIER_CREATE en base et à l’écran
- [x] Pas d’action modifier/supprimer
- [x] AGENT interdit

## 10 RBAC
- [x] Matrice API par rôle (extraite des `@PreAuthorize`)
- [x] Matrice UI par rôle (RBAC_NAV)

## 11 Multi-tenant
- [x] Recherche et GET/PUT cross-org → pas de donnée, 404

## 12 Sécurité
- [x] XSS stocké non exécuté
- [x] Injection SQL dans `q`
- [x] JWT absent, altéré, confusion HS256
- [x] CORS origine inconnue
- [x] En-têtes nosniff et frame

## 13 Accessibilité
- [x] axe login
- [x] axe dashboard et usagers
- [x] Échap ferme la modale RDV

## 14 Responsive
- [x] 360 / 768 / 1280 / 1920 sans scroll horizontal sur le login
- [x] Snapshot login

## 15 i18n
- [x] FR / EN / PT et persistance
- [x] Format monétaire

## 16 Performance
- [x] Vues < 5 s en local (garde-fou, voir DECISIONS)
- [x] Nombre d’appels usagers borné

## 17 Parcours
- [x] J1 validation + encaissement + clôture + audit
- [x] J2 incomplet puis resoumission
- [x] J6 hors-ligne puis reprise

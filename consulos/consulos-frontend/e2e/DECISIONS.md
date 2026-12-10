# Décisions E2E

## Ports
Le dépôt n’écoute pas sur 3000 / 8080 / 8025 : ces ports sont pris par d’autres projets.
Les tests ciblent le front Vite **3011** (3010 est occupé par une autre application locale), l’API **8082**, Postgres **5436**, Redis **6380**, MinIO **9002**, la boîte mail **8026**. Le lien de réinitialisation suit `CONSULOS_RESET_URL` (défaut `http://127.0.0.1:3011/reset-password?token=`).

## Numéro d’usager
Le format généré est `{préfixe org}-{année}-{séquence}` (`GNB-2026-00042`), pas le littéral `ORG-YYYY-NNNNN`. Le préfixe est le code pays de l’organisation. Les tests assertent cette règle réelle.

## Remboursement
`StatutEncaissement.REMBOURSE` existe, mais aucun contrôleur ni bouton ne permet de l’atteindre. Les tests couvrent exonération, partiel et payé. Un remboursement applicatif n’est pas inventé.

## Rate limit et parallélisme
Le filtre compte toutes les connexions, y compris les réussies, par IP (et par `X-Forwarded-For`). Chaque session de test envoie une IP unique. Le test de rate limit est `serial` et utilise une IP réservée, puis vide Redis.

## Jeton d’accès
Le refresh token tourne à chaque `/auth/refresh`. Depuis E2E-006, Redis garde un jeton par session (`rt:{userId}:{token}`) : deux contextes du même utilisateur peuvent travailler en parallèle. La déconnexion ne révoque que le jeton présenté.

## Cookie SameSite sous WebKit
Le serveur envoie `SameSite=Strict; HttpOnly`. Chromium/Firefox le reflètent dans `context.cookies()`, WebKit (Playwright) remonte souvent `sameSite: "None"` dans le jar. L’assertion E2E lit donc les en-têtes `Set-Cookie` de `/auth/login`.

## Garde-fou de performance
L’objectif produit de 2 s concerne une build de production. En `vite dev`, le budget local des tests est 5 s sur Chromium et 12 s sur Firefox/WebKit/mobile (moteurs plus lents sous Vite HMR), pour rester un signal de régression sans être faux à cause du transpileur.

## HSTS
HSTS n’est exigé qu’en HTTPS de production. Les tests de dev vérifient `X-Content-Type-Options` et `X-Frame-Options`.

## Langue
Le sélecteur FR/EN/PT est dans l’en-tête et la valeur est stockée dans `localStorage` (`consulos-lang`), car aucune bascule n’existait alors que les trois catalogues étaient déjà chargés.

## Mobile / tablette
Sous `lg`, la sidebar est dans un Sheet. Les fixtures attendent `user-menu` (pas le lien « Tableau de bord »). `ShellPage.ensureNavOpen()` ouvre le menu au besoin. Les clics sensibles passent par `clickStable` (scroll + `force`) à cause du header sticky et des tableaux larges.

## Snapshot visuelle
`toHaveScreenshot('login.png')` ne tourne que sur Chromium : WebKit / Pixel / iPad bloquent parfois indéfiniment sur la capture. Les autres projets vérifient heading + absence d’overflow horizontal.

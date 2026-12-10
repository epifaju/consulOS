import { test, expect } from '@playwright/test'
import { LoginPage } from '../../pages/login.page'
import { uniqueForwardedFor } from '../../helpers/env'
import { findEmails } from '../../fixtures/mail.fixture'
import { query } from '../../fixtures/db.fixture'

const RESET_EMAIL = 'resetme@consulos.local'
const HASH = '$2b$12$BXEkQ5aHPdeGaGSb.ScvtOUl5iwZ6iB1a45XZTHHPncr79VEG5Yxm'
const NEW_PASSWORD = 'Nouveau123!'

test.beforeAll(async () => {
  await query(
    `INSERT INTO users (organisation_id, email, password_hash, nom, prenom, role_id, actif)
     SELECT o.id, $1::varchar, $2::varchar, 'Reset', 'E2E', r.id, true
     FROM organisations o, roles r
     WHERE o.code = 'GNB-FR' AND r.code = 'ROLE_AGENT'
       AND NOT EXISTS (SELECT 1 FROM users u WHERE u.email = $1::varchar)`,
    [RESET_EMAIL, HASH],
  )
  await query(`UPDATE users SET password_hash = $2, actif = true WHERE email = $1`, [RESET_EMAIL, HASH])
})

test.afterAll(async () => {
  await query(`UPDATE users SET password_hash = $2 WHERE email = $1`, [RESET_EMAIL, HASH])
})

test.describe('Mot de passe oublié', () => {
  test.beforeEach(async ({ context }) => {
    await context.setExtraHTTPHeaders({ 'X-Forwarded-For': uniqueForwardedFor() })
  })

  test('@critical le lien reçu permet de se reconnecter avec le nouveau mot de passe', async ({ page }) => {
    await page.goto('/forgot-password')
    await page.getByLabel(/e-mail|email/i).fill(RESET_EMAIL)
    await page.getByRole('button', { name: /envoyer le lien|send the link|enviar/i }).click()
    await expect(page.getByText(/si un compte existe/i)).toBeVisible()

    let token = ''
    await expect.poll(async () => {
      const mails = await findEmails(RESET_EMAIL)
      const found = mails.map((mail) => mail.body).join('\n')
      token = found.match(/reset-password\?token=([A-Za-z0-9_-]+)/)?.[1] ?? ''
      return token
    }, { timeout: 20_000 }).not.toBe('')

    await page.goto(`/reset-password?token=${encodeURIComponent(token)}`)
    await page.getByLabel(/nouveau mot de passe|new password|nova palavra-passe/i).fill(NEW_PASSWORD)
    await page.getByLabel(/confirmer le mot de passe|confirm password|confirmar/i).fill(NEW_PASSWORD)
    await page.getByRole('button', { name: /enregistrer|save|guardar/i }).click()
    await expect(page.getByText(/mot de passe mis à jour|password updated/i)).toBeVisible()

    const login = new LoginPage(page)
    await page.goto('/login')
    await login.submit(RESET_EMAIL, NEW_PASSWORD)
    await expect(page).not.toHaveURL(/\/login/)
  })

  test('un jeton déjà utilisé est refusé', async ({ page }) => {
    await page.goto('/reset-password?token=token-deja-consomme-e2e')
    await page.getByLabel(/nouveau mot de passe/i).fill(NEW_PASSWORD)
    await page.getByLabel(/confirmer le mot de passe/i).fill(NEW_PASSWORD)
    await page.getByRole('button', { name: /^enregistrer$/i }).click()
    await expect(page.getByText(/expiré ou a déjà été utilisé|expired or already used/i)).toBeVisible()
  })

  test('la réponse ne révèle pas si l’e-mail existe', async ({ page }) => {
    await page.goto('/forgot-password')
    await page.getByLabel(/e-mail|email/i).fill('personne-inexistante@consulos.local')
    await page.getByRole('button', { name: /envoyer le lien/i }).click()
    await expect(page.getByText(/si un compte existe/i)).toBeVisible()
    await expect(page.getByText(/introuvable|n'existe pas|unknown user/i)).toHaveCount(0)
  })
})

import { test, expect } from '../../fixtures/auth.fixture'
import { uniqueLabel } from '../../fixtures/api.fixture'
import { findEmails } from '../../fixtures/mail.fixture'
import { clickStable } from '../../helpers/click'

test.describe('Administration', () => {
  test('@smoke @critical ADMIN consulte les agents, les rôles et les paramètres', async ({ admin }) => {
    await admin.page.goto('/administration/users')
    await expect(admin.page.getByRole('heading', { name: /gestion des agents/i })).toBeVisible()
    await admin.page.getByRole('link', { name: /^rôles$/i }).click()
    await expect(admin.page.getByText(/lecture seule/i)).toBeVisible()
    await admin.page.getByRole('link', { name: /paramètres/i }).click()
    await expect(admin.page.getByRole('heading', { name: /paramètres du poste/i })).toBeVisible()
  })

  test('@critical un agent créé reçoit un mot de passe temporaire par e-mail', async ({ admin }) => {
    const email = `${uniqueLabel('agent').toLowerCase()}@consulos.local`
    await admin.page.goto('/administration/users')
    await clickStable(admin.page.getByRole('button', { name: /nouvel agent/i }))
    await admin.page.getByLabel(/^nom$/i).fill('Nouveau')
    await admin.page.getByLabel(/prénom/i).fill('Agent')
    await admin.page.getByLabel(/^email$/i).fill(email)
    await clickStable(admin.page.getByRole('combobox'))
    await clickStable(admin.page.getByRole('option', { name: /agent métier/i }))
    const created = admin.page.waitForResponse(
      (response) => response.request().method() === 'POST' && /\/users(?:\?|$)/.test(response.url()),
    )
    await clickStable(admin.page.getByRole('button', { name: /^enregistrer$/i }))
    const settled = await created
    expect(settled.ok(), await settled.text()).toBeTruthy()
    await expect.poll(async () => (await findEmails(email)).length, { timeout: 30_000 }).toBeGreaterThan(0)
  })

  test('@rbac un non-admin ne peut pas ouvrir l’administration', async ({ agent, superviseur, caissier, accueil }) => {
    for (const session of [agent, superviseur, caissier, accueil]) {
      await session.page.goto('/administration/users')
      await expect(session.page.getByRole('heading', { name: /accès refusé/i })).toBeVisible()
    }
  })

  test('un compte désactivé ne peut plus se connecter', async ({ admin, browser }) => {
    const email = 'inactive@consulos.local'
    await admin.page.goto('/login')
    const context = await browser.newContext()
    const page = await context.newPage()
    await page.goto('/login')
    await page.getByTestId('login-email').fill(email)
    await page.getByTestId('login-password').fill('Admin1234!')
    await page.getByTestId('login-submit').click()
    await expect(page.getByRole('alert')).toHaveText(/inactif/i)
    await context.close()
  })
})

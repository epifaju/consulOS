import { test, expect } from '../../fixtures/auth.fixture'

test.describe('Tableau de bord', () => {
  test('@smoke SUPERVISEUR voit les indicateurs et les graphiques', async ({ superviseur }) => {
    await superviseur.page.goto('/')
    await expect(superviseur.page.getByRole('heading', { name: /tableau de bord/i })).toBeVisible()
    await expect(superviseur.page.getByText(/dossiers ouverts/i)).toBeVisible()
    // Cartes graphiques montées (Recharts peut rester sans série si le dataset est vide).
    await expect(superviseur.page.getByText(/dossiers par service|cases by|processos por/i)).toBeVisible({
      timeout: 15_000,
    })
    await expect(superviseur.page.getByText(/recettes par mode|revenue by|receitas por/i)).toBeVisible()
  })

  test('AGENT voit un tableau de bord limité, sans indicateurs de supervision', async ({ agent }) => {
    await agent.page.goto('/')
    await expect(agent.page.getByText(/utilisez le menu/i)).toBeVisible()
    await expect(agent.page.getByText(/dossiers ouverts/i)).toHaveCount(0)
  })

  test('une erreur API du tableau de bord reste affichable sans casser la page', async ({ superviseur }) => {
    await superviseur.page.route('**/api/v1/dashboard/stats**', async (route) => {
      await route.fulfill({
        status: 500,
        contentType: 'application/json',
        body: JSON.stringify({ success: false, message: 'indisponible' }),
      })
    })
    await superviseur.page.goto('/')
    await expect(superviseur.page.getByRole('heading', { name: /tableau de bord/i })).toBeVisible()
  })
})

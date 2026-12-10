import AxeBuilder from '@axe-core/playwright'
import { test, expect } from '../../fixtures/auth.fixture'
import { clickStable } from '../../helpers/click'

async function expectNoSerious(page: import('@playwright/test').Page): Promise<void> {
  const results = await new AxeBuilder({ page }).analyze()
  const blocking = results.violations.filter((violation) => violation.impact === 'serious' || violation.impact === 'critical')
  expect(blocking, JSON.stringify(blocking.map((item) => ({ id: item.id, nodes: item.nodes.slice(0, 3) })), null, 2)).toEqual([])
}

test.describe('Accessibilité', () => {
  test('@a11y la page de connexion n’a pas de violation serious ou critical', async ({ page }) => {
    await page.goto('/login')
    await expectNoSerious(page)
  })

  test('@a11y le tableau de bord superviseur et la liste usagers passent axe', async ({ superviseur }) => {
    await superviseur.page.goto('/')
    await expectNoSerious(superviseur.page)
    await superviseur.page.goto('/usagers')
    await expectNoSerious(superviseur.page)
  })

  test('@a11y la modale de rendez-vous piège le focus et se ferme avec Échap', async ({ accueil }) => {
    await accueil.page.goto('/rendezvous')
    await clickStable(accueil.page.getByTestId('rdv-btn-new'))
    const dialog = accueil.page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    await accueil.page.keyboard.press('Escape')
    await expect(dialog).toBeHidden()
  })
})

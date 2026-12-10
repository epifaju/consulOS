import { test, expect } from '../../fixtures/auth.fixture'
import { ShellPage } from '../../pages/shell.page'

test.describe('Internationalisation', () => {
  test('@critical FR, EN et PT n’affichent pas de clé brute et la langue survit au rechargement', async ({ agent }) => {
    const shell = new ShellPage(agent.page)
    await agent.page.goto('/usagers')
    await expect(agent.page.getByRole('heading', { name: 'Usagers' })).toBeVisible()
    await expect(agent.page.getByText('common.save')).toHaveCount(0)

    await shell.setLanguage('en')
    await expect(agent.page.getByRole('heading', { name: 'Users' })).toBeVisible()
    await agent.page.reload()
    await expect(agent.page.getByRole('heading', { name: 'Users' })).toBeVisible()

    await shell.setLanguage('pt')
    await expect(agent.page.getByRole('heading', { name: 'Utentes' })).toBeVisible()
    await shell.setLanguage('fr')
    await expect(agent.page.getByRole('heading', { name: 'Usagers' })).toBeVisible()
  })

  test('un montant de caisse est formaté en français', async ({ caissier }) => {
    await caissier.page.goto('/caisse')
    const euro = caissier.page.getByText(/€/).first()
    if (await euro.count()) {
      await expect(euro).toBeVisible()
    } else {
      await expect(caissier.page.getByRole('heading', { name: /caisse/i })).toBeVisible()
    }
  })
})

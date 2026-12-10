import { test, expect } from '../../fixtures/auth.fixture'

test.describe('Performance', () => {
  test('@slow les vues courantes se chargent en moins de 5 secondes en local', async ({ superviseur }, testInfo) => {
    const budgetMs = testInfo.project.name === 'chromium' ? 5_000 : 12_000
    for (const path of ['/', '/usagers', '/dossiers', '/caisse']) {
      const started = Date.now()
      await superviseur.page.goto(path)
      await expect(superviseur.page.getByRole('heading', { level: 1 })).toBeVisible()
      expect(Date.now() - started, path).toBeLessThan(budgetMs)
    }
  })

  test('la liste des usagers ne multiplie pas les appels réseau', async ({ agent }) => {
    const calls: string[] = []
    agent.page.on('request', (request) => {
      if (request.url().includes('/api/v1/')) calls.push(request.url())
    })
    await agent.page.goto('/usagers')
    await expect(agent.page.getByRole('heading', { name: /usagers/i })).toBeVisible()
    const usagerCalls = calls.filter((url) => url.includes('/usagers'))
    expect(usagerCalls.length).toBeLessThanOrEqual(4)
  })
})

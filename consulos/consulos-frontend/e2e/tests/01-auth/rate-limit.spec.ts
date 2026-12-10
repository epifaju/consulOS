import { test, expect } from '@playwright/test'
import { LoginPage } from '../../pages/login.page'
import { clearLoginRateLimit } from '../../helpers/rateLimit'
import { USERS } from '../../helpers/users'

test.describe.configure({ mode: 'serial' })

test.describe('Rate limiting de connexion', () => {
  const blockedIp = '198.51.100.44'

  test.beforeEach(async ({ context }) => {
    clearLoginRateLimit()
    await context.setExtraHTTPHeaders({ 'X-Forwarded-For': blockedIp })
  })

  test('@security la 6e tentative renvoie 429 puis le reset Redis débloque', async ({ page }) => {
    const login = new LoginPage(page)
    await login.open()
    for (let attempt = 1; attempt <= 5; attempt += 1) {
      const response = page.waitForResponse((res) => res.url().includes('/auth/login'))
      await login.submit(USERS.agent.email, 'Mauvais123!')
      expect((await response).status()).toBe(401)
    }
    const blocked = page.waitForResponse((res) => res.url().includes('/auth/login'))
    await login.submit(USERS.agent.email, 'Mauvais123!')
    expect((await blocked).status()).toBe(429)
    await expect(page.getByRole('alert')).toHaveText(/trop de tentatives/i)

    clearLoginRateLimit()
    const allowed = page.waitForResponse((res) => res.url().includes('/auth/login') && res.ok())
    await login.submit(USERS.agent.email, USERS.agent.password)
    expect((await allowed).ok()).toBe(true)
    await expect(page).not.toHaveURL(/\/login/)
  })
})

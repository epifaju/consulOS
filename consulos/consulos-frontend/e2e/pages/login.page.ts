import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'

export class LoginPage {
  constructor(private readonly page: Page) {}

  async open(): Promise<void> {
    await this.page.goto('/login', { waitUntil: 'domcontentloaded' })
    await expect(this.page.getByRole('heading', { name: 'ConsulOS' })).toBeVisible()
  }

  async submit(email: string, password: string): Promise<void> {
    await this.page.getByTestId('login-email').fill(email)
    await this.page.getByTestId('login-password').fill(password)
    await this.page.getByTestId('login-submit').click()
    const pending = this.page.getByRole('button', { name: /connexion en cours|signing in|a iniciar sessão/i })
    const sent = await pending
      .waitFor({ state: 'visible', timeout: 1500 })
      .then(() => true)
      .catch(() => false)
    if (!sent) {
      return
    }
    const settled = await this.page.waitForResponse(
      (candidate) => candidate.url().includes('/auth/login') && candidate.request().method() === 'POST',
      { timeout: 20_000 },
    )
    expect(settled.status(), await settled.text()).toBeLessThan(500)
  }
}

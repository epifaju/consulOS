import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'

export class ShellPage {
  constructor(private readonly page: Page) {}

  async ensureNavOpen(): Promise<void> {
    const menuButton = this.page.getByTestId('nav-open-menu')
    if (!(await menuButton.isVisible().catch(() => false))) {
      return
    }
    const anyNavLink = this.page.getByRole('link', { name: /tableau de bord|dashboard|painel|usagers|users/i }).first()
    if (await anyNavLink.isVisible().catch(() => false)) {
      return
    }
    await menuButton.click()
    await expect(anyNavLink).toBeVisible()
  }

  async logout(): Promise<void> {
    await this.page.getByTestId('user-menu').click()
    await this.page.getByTestId('logout').click()
    await expect(this.page).toHaveURL(/\/login/)
  }

  async openNav(name: RegExp): Promise<void> {
    await this.ensureNavOpen()
    await this.page.getByRole('link', { name }).click()
  }

  async expectNavLink(name: RegExp): Promise<void> {
    await this.ensureNavOpen()
    await expect(this.page.getByRole('link', { name })).toBeVisible()
  }

  async setLanguage(lang: 'fr' | 'en' | 'pt'): Promise<void> {
    await this.page.getByTestId('app-lang').selectOption(lang)
  }
}

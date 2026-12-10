import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'

export class CaissePage {
  constructor(private readonly page: Page) {}

  async open(): Promise<void> {
    await this.page.goto('/caisse')
    await expect(this.page.getByRole('heading', { name: /caisse|cashier|caixa/i })).toBeVisible()
  }

  async createDue(usagerTerm: string, amount: string): Promise<void> {
    await this.page.getByPlaceholder(/rechercher un usager|search a user|pesquisar um utente/i).fill(usagerTerm)
    await this.page.getByRole('button', { name: new RegExp(usagerTerm, 'i') }).first().click()
    await this.page.getByRole('spinbutton').fill(amount)
    await this.page.getByRole('button', { name: /créer encaissement|create receipt|criar recebimento/i }).click()
  }
}

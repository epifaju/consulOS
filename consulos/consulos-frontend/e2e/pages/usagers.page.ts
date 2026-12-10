import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'

export class UsagersPage {
  constructor(private readonly page: Page) {}

  async open(): Promise<void> {
    await this.page.goto('/usagers')
    await expect(this.page.getByRole('heading', { name: /usagers|users|utentes/i })).toBeVisible()
  }

  async search(term: string): Promise<void> {
    await this.page.getByPlaceholder(/rechercher par nom|search by name|pesquisar/i).fill(term)
  }

  async startCreate(): Promise<void> {
    await this.page.getByRole('button', { name: /nouvel usager|new user|novo utente/i }).click()
    await expect(this.page).toHaveURL(/\/usagers\/new/)
  }

  async fillIdentity(nom: string, prenom: string, email?: string): Promise<void> {
    await this.page.getByLabel(/^nom$|^name$/i).fill(nom)
    await this.page.getByLabel(/prénom|first name|nome próprio/i).fill(prenom)
    if (email) {
      await this.page.getByLabel(/^email$/i).fill(email)
    }
  }

  async save(): Promise<void> {
    await this.page.getByRole('button', { name: /enregistrer|save|guardar/i }).click()
  }
}

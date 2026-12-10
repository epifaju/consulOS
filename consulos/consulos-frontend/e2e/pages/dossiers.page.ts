import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'
import { clickStable } from '../helpers/click'

export class DossiersPage {
  constructor(private readonly page: Page) {}

  async openCreate(): Promise<void> {
    await this.page.goto('/dossiers/new')
    await expect(this.page.getByRole('heading', { level: 1 })).toBeVisible()
  }

  async pickUsager(term: string): Promise<void> {
    await this.page.getByPlaceholder(/rechercher par nom|search by name|pesquisar por nome/i).fill(term)
    await clickStable(this.page.getByRole('button', { name: new RegExp(term, 'i') }).first())
    await clickStable(this.page.getByRole('button', { name: /suivant|next|seguinte/i }))
  }

  async pickFirstService(): Promise<void> {
    await clickStable(this.page.locator('button').filter({ hasText: /€|passeport|passport/i }).first())
    await clickStable(this.page.getByRole('button', { name: /suivant|next|seguinte/i }))
  }

  async confirmCreate(): Promise<void> {
    await clickStable(this.page.getByRole('button', { name: /créer le dossier|create case|criar o processo/i }))
    await expect(this.page).toHaveURL(/\/dossiers\/[0-9a-f-]{36}/i)
  }

  async transition(statut: string): Promise<void> {
    const button = this.page.getByTestId(`dossier-btn-transition-${statut}`)
    const needsMotif = (await button.getAttribute('data-requires-motif')) === 'true'
    if (needsMotif) {
      await button.click()
      return
    }
    const response = this.page.waitForResponse(
      (candidate) => candidate.url().includes('/transition') && candidate.request().method() === 'POST',
    )
    await button.click()
    const settled = await response
    expect(settled.ok(), await settled.text()).toBeTruthy()
  }

  async confirmMotif(motif: string): Promise<void> {
    const response = this.page.waitForResponse(
      (candidate) => candidate.url().includes('/transition') && candidate.request().method() === 'POST',
    )
    await this.page.getByPlaceholder(/motif \(obligatoire\)|reason \(required\)|motivo \(obrigatório\)/i).fill(motif)
    await this.page.getByRole('button', { name: /^confirmer$|^confirm$|^confirmar$/i }).click()
    const settled = await response
    expect(settled.ok(), await settled.text()).toBeTruthy()
  }
}

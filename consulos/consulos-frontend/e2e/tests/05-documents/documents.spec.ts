import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { test, expect } from '../../fixtures/auth.fixture'
import { createDossier, createUsager } from '../../fixtures/api.fixture'

const files = path.join(path.dirname(fileURLToPath(import.meta.url)), '../../test-files')

async function openDossierDocuments(page: import('@playwright/test').Page, dossierId: string): Promise<void> {
  await page.goto(`/dossiers/${dossierId}`)
  await page.getByRole('tab', { name: /^documents$/i }).click()
  await page.getByRole('button', { name: /ajouter un document/i }).click()
}

test.describe('Documents', () => {
  test('@critical AGENT dépose un PDF sur le dossier et le voit dans la liste', async ({ agent }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    await openDossierDocuments(agent.page, dossier.id)
    await agent.page.getByTestId('document-file-input').setInputFiles(path.join(files, 'valid.pdf'))
    await agent.page.getByRole('button', { name: /^envoyer$/i }).click()
    await expect(agent.page.getByText(/valid\.pdf/i)).toBeVisible()
  })

  test('un exécutable et un fichier de plus de 10 Mo sont refusés', async ({ agent }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    await openDossierDocuments(agent.page, dossier.id)
    await agent.page.getByTestId('document-file-input').setInputFiles(path.join(files, 'malware.exe'))
    await expect(agent.page.getByText(/non autorisé/i)).toBeVisible()
    await agent.page.getByTestId('document-file-input').setInputFiles(path.join(files, 'big-11mb.pdf'))
    await expect(agent.page.getByText(/trop volumineux/i)).toBeVisible()
  })

  test('la page Documents liste les pièces et ACCUEIL en est exclu', async ({ agent, accueil }) => {
    await agent.page.goto('/documents')
    await expect(agent.page.getByRole('heading', { name: /^documents$/i })).toBeVisible()
    await accueil.page.goto('/documents')
    await expect(accueil.page.getByRole('heading', { name: /accès refusé/i })).toBeVisible()
  })

  test('@security un nom de fichier avec traversal ne s’affiche pas tel quel', async ({ agent }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    await openDossierDocuments(agent.page, dossier.id)
    await agent.page.getByTestId('document-file-input').setInputFiles({
      name: '../../etc/passwd.pdf',
      mimeType: 'application/pdf',
      buffer: Buffer.from('%PDF-1.4\n%%EOF\n'),
    })
    await agent.page.getByRole('button', { name: /^envoyer$/i }).click()
    await expect(agent.page.getByText('passwd.pdf')).toBeVisible()
    await expect(agent.page.getByText('../')).toHaveCount(0)
  })
})

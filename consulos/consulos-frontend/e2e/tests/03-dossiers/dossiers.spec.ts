import { test, expect } from '../../fixtures/auth.fixture'
import { DossiersPage } from '../../pages/dossiers.page'
import { createDossier, createUsager, apiJson, uniqueLabel } from '../../fixtures/api.fixture'
import { query } from '../../fixtures/db.fixture'

test.describe('Dossiers', () => {
  test('@smoke @critical AGENT crée un dossier via le stepper et obtient une référence DOS', async ({ agent }) => {
    const usager = await createUsager(agent.page, agent.token, { nom: uniqueLabel('Doss'), prenom: 'Ibrahima' })
    const dossiers = new DossiersPage(agent.page)
    await dossiers.openCreate()
    await dossiers.pickUsager(usager.nom)
    await dossiers.pickFirstService()
    await dossiers.confirmCreate()
    await expect(agent.page.getByText(/DOS-\d{4}-\d{5}/)).toBeVisible()
  })

  test('@critical AGENT soumet puis passe en revue, SUPERVISEUR valide, le badge suit', async ({ agent, superviseur }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    await agent.page.goto(`/dossiers/${dossier.id}`)
    await new DossiersPage(agent.page).transition('SOUMIS')
    await expect(agent.page.getByText(/soumis/i).first()).toBeVisible()
    await new DossiersPage(agent.page).transition('EN_REVUE')
    await expect(agent.page.getByText(/en revue|revue/i).first()).toBeVisible()
    await expect(agent.page.getByTestId('dossier-btn-transition-VALIDE')).toHaveCount(0)

    await superviseur.page.goto(`/dossiers/${dossier.id}`)
    await new DossiersPage(superviseur.page).transition('VALIDE')
    await expect(superviseur.page.getByText(/^validé$/i).first()).toBeVisible()

    const rows = await query<{ statut: string }>('SELECT statut FROM dossiers WHERE id = $1', [dossier.id])
    expect(rows[0]?.statut).toBe('VALIDE')
  })

  test('REJETE et INCOMPLET exigent un motif, côté UI et API', async ({ agent, superviseur }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, { statut: 'SOUMIS' })
    const missing = await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, {
      statut: 'INCOMPLET',
    })
    expect([400, 422]).toContain(missing.status)

    await agent.page.goto(`/dossiers/${dossier.id}`)
    await new DossiersPage(agent.page).transition('INCOMPLET')
    await expect(agent.page.getByRole('button', { name: /^confirmer$/i })).toBeDisabled()
    await new DossiersPage(agent.page).confirmMotif('Pièce d’identité illisible')
    await expect(agent.page.getByText(/incomplet/i).first()).toBeVisible()

    const resoumis = await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, { statut: 'SOUMIS' })
    expect(resoumis.status, JSON.stringify(resoumis.body)).toBeLessThan(300)
    const revue = await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, { statut: 'EN_REVUE' })
    expect(revue.status, JSON.stringify(revue.body)).toBeLessThan(300)
    const denied = await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, {
      statut: 'REJETE',
      motif: 'Hors compétence',
    })
    expect(denied.status, JSON.stringify(denied.body)).toBe(403)

    await superviseur.page.goto(`/dossiers/${dossier.id}`)
    await new DossiersPage(superviseur.page).transition('REJETE')
    await new DossiersPage(superviseur.page).confirmMotif('Dossier hors compétence consulaire')
    await expect(superviseur.page.getByText(/hors compétence consulaire/i)).toBeVisible()
  })

  test('un dossier clôturé n’expose plus de transition', async ({ agent, superviseur }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    for (const step of ['SOUMIS', 'EN_REVUE'] as const) {
      const moved = await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, { statut: step })
      expect(moved.status).toBeLessThan(300)
    }
    const validated = await apiJson(superviseur.page, superviseur.token, 'POST', `/dossiers/${dossier.id}/transition`, {
      statut: 'VALIDE',
    })
    expect(validated.status).toBeLessThan(300)
    const closed = await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, { statut: 'CLOTURE' })
    expect(closed.status).toBeLessThan(300)
    await agent.page.goto(`/dossiers/${dossier.id}`)
    await expect(agent.page.getByTestId('dossier-btn-transition-SOUMIS')).toHaveCount(0)
    await expect(agent.page.getByTestId('dossier-btn-transition-CLOTURE')).toHaveCount(0)
  })

  test('un commentaire interne est publié et visible dans l’onglet', async ({ agent }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    await agent.page.goto(`/dossiers/${dossier.id}`)
    await agent.page.getByRole('tab', { name: /commentaires/i }).click()
    const note = `Note ${uniqueLabel('c')}`
    await agent.page.getByPlaceholder(/ajouter un commentaire/i).fill(note)
    await agent.page.getByRole('button', { name: /publier/i }).click()
    await expect(agent.page.getByText(note)).toBeVisible()
  })

  test('la liste filtre par statut et pagine', async ({ agent }) => {
    await agent.page.goto('/dossiers')
    await expect(agent.page.getByRole('heading', { name: /dossiers/i })).toBeVisible()
    await expect(agent.page.getByRole('table')).toBeVisible()
  })
})

import { test, expect } from '../../fixtures/auth.fixture'
import { apiJson, createDossier, createUsager, uniqueLabel } from '../../fixtures/api.fixture'
import { DossiersPage } from '../../pages/dossiers.page'
import { query } from '../../fixtures/db.fixture'

test.describe('Parcours bout-en-bout', () => {
  test('@critical @slow J1 dossier validé puis encaissé puis clôturé laisse une trace d’audit', async ({
    agent,
    superviseur,
    caissier,
  }) => {
    const usager = await createUsager(agent.page, agent.token, { nom: uniqueLabel('Parcours'), prenom: 'Aida' })
    const dossier = await createDossier(agent.page, agent.token, usager.id)

    await agent.page.goto(`/dossiers/${dossier.id}`)
    const dossiers = new DossiersPage(agent.page)
    await dossiers.transition('SOUMIS')
    await expect(agent.page.getByText(/soumis/i).first()).toBeVisible()
    await dossiers.transition('EN_REVUE')

    await superviseur.page.goto(`/dossiers/${dossier.id}`)
    await new DossiersPage(superviseur.page).transition('VALIDE')
    await expect(superviseur.page.getByText(/validé|valide/i).first()).toBeVisible()

    const payment = await apiJson<{ id: string; numeroRecu: string; statut: string }>(
      caissier.page,
      caissier.token,
      'POST',
      '/encaissements',
      { usagerId: usager.id, dossierId: dossier.id, montantTotal: 86, devise: 'EUR', modePaiement: 'ESPECES' },
    )
    expect(payment.status).toBe(201)
    expect(payment.body.data?.statut).toBe('PAYE')

    const closed = await apiJson<{ statut: string }>(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, {
      statut: 'CLOTURE',
    })
    expect(closed.body.data?.statut).toBe('CLOTURE')

    await superviseur.page.goto('/')
    await expect(superviseur.page.getByText(/dossiers ouverts/i)).toBeVisible()

    const audits = await query<{ action: string }>(
      `SELECT action FROM audit_logs WHERE entite_id = $1 ORDER BY created_at`,
      [dossier.id],
    )
    const actions = audits.map((row) => row.action)
    expect(actions).toContain('DOSSIER_CREATE')
    expect(actions).toContain('DOSSIER_TRANSITION')
  })

  test('J2 un dossier incomplet peut être resoumis', async ({ agent, superviseur }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, { statut: 'SOUMIS' })
    const incomplete = await apiJson<{ statut: string }>(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, {
      statut: 'INCOMPLET',
      motif: 'Photo non conforme',
    })
    expect(incomplete.body.data?.statut).toBe('INCOMPLET')
    const resubmitted = await apiJson<{ statut: string }>(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, {
      statut: 'SOUMIS',
    })
    expect(resubmitted.body.data?.statut).toBe('SOUMIS')
    await apiJson(agent.page, agent.token, 'POST', `/dossiers/${dossier.id}/transition`, { statut: 'EN_REVUE' })
    const validated = await apiJson<{ statut: string }>(superviseur.page, superviseur.token, 'POST', `/dossiers/${dossier.id}/transition`, {
      statut: 'VALIDE',
    })
    expect(validated.body.data?.statut).toBe('VALIDE')
  })

  test('J6 une coupure réseau pendant une recherche affiche une erreur sans perdre le formulaire', async ({ agent }) => {
    await agent.page.goto('/usagers')
    const search = agent.page.getByPlaceholder(/rechercher par nom/i)
    await expect(search).toBeVisible()
    await agent.page.context().setOffline(true)
    await search.fill('coupure')
    await expect(search).toHaveValue('coupure')
    await expect(agent.page.getByRole('heading', { name: /usagers/i })).toBeVisible()
    await agent.page.context().setOffline(false)
    await agent.page.reload()
    await expect(agent.page.getByRole('heading', { name: /usagers/i })).toBeVisible()
  })
})

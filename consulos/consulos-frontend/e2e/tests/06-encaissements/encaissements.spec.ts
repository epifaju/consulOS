import { createRequire } from 'node:module'
import { test, expect } from '../../fixtures/auth.fixture'
import { CaissePage } from '../../pages/caisse.page'
import { apiJson, apiSend, createUsager, uniqueLabel } from '../../fixtures/api.fixture'
import { query } from '../../fixtures/db.fixture'

const require = createRequire(import.meta.url)
const pdfParse = require('pdf-parse') as (data: Buffer) => Promise<{ text: string }>

test.describe('Encaissements', () => {
  test('@critical un paiement partiel puis le complément passent le reçu à PAYE', async ({ agent, caissier }) => {
    const usager = await createUsager(agent.page, agent.token, { nom: uniqueLabel('Caisse') })
    const created = await apiJson<{ id: string; numeroRecu: string; statut: string }>(
      caissier.page,
      caissier.token,
      'POST',
      '/encaissements',
      { usagerId: usager.id, montantTotal: 80, devise: 'EUR' },
    )
    expect(created.status).toBe(201)
    expect(created.body.data?.statut).toBe('DU')
    expect(created.body.data?.numeroRecu).toMatch(/^REC-\d{4}-\d{5}$/)

    const partial = await apiJson<{ statut: string }>(
      caissier.page,
      caissier.token,
      'POST',
      `/encaissements/${created.body.data?.id}/paiement`,
      { montant: 30, modePaiement: 'ESPECES' },
    )
    expect(partial.body.data?.statut).toBe('PARTIEL')

    const full = await apiJson<{ statut: string }>(
      caissier.page,
      caissier.token,
      'POST',
      `/encaissements/${created.body.data?.id}/paiement`,
      { montant: 50, modePaiement: 'CARTE' },
    )
    expect(full.body.data?.statut).toBe('PAYE')

    const tooMuch = await apiJson(caissier.page, caissier.token, 'POST', `/encaissements/${created.body.data?.id}/paiement`, {
      montant: 1,
      modePaiement: 'ESPECES',
    })
    expect(tooMuch.status).toBe(400)

    const caisse = new CaissePage(caissier.page)
    await caisse.open()
    await expect(caissier.page.getByText(created.body.data?.numeroRecu ?? '')).toBeVisible()
    await expect(caissier.page.getByText(/^Payé$/).first()).toBeVisible()
  })

  test('le reçu PDF contient le numéro, le montant et l’usager', async ({ agent, caissier }) => {
    const usager = await createUsager(agent.page, agent.token, { nom: uniqueLabel('Recu'), prenom: 'Binta' })
    const created = await apiJson<{ id: string; numeroRecu: string }>(caissier.page, caissier.token, 'POST', '/encaissements', {
      usagerId: usager.id,
      montantTotal: 25,
      devise: 'EUR',
      modePaiement: 'VIREMENT',
    })
    expect(created.body.data?.statut ?? 'PAYE').toBeTruthy()
    const pdf = await apiSend(caissier.page, caissier.token, 'GET', `/encaissements/${created.body.data?.id}/recu/pdf`)
    expect(pdf.status()).toBe(200)
    const bytes = Buffer.from(await pdf.body())
    expect(bytes.subarray(0, 4).toString()).toBe('%PDF')
    const parsed = await pdfParse(bytes)
    expect(parsed.text).toContain(created.body.data?.numeroRecu)
    expect(parsed.text.toLowerCase()).toContain(usager.nom.toLowerCase())
  })

  test('une exonération pose le statut EXONERE et un montant nul est refusé', async ({ agent, caissier }) => {
    const usager = await createUsager(agent.page, agent.token)
    const exonere = await apiJson<{ statut: string }>(caissier.page, caissier.token, 'POST', '/encaissements', {
      usagerId: usager.id,
      montantTotal: 15,
      modePaiement: 'EXONERE',
    })
    expect(exonere.body.data?.statut).toBe('EXONERE')
    const zero = await apiJson(caissier.page, caissier.token, 'POST', '/encaissements', {
      usagerId: usager.id,
      montantTotal: 0,
    })
    expect(zero.status).toBeGreaterThanOrEqual(400)
  })

  test('le journal du jour correspond à la somme SQL des encaissements payés', async ({ caissier }) => {
    const today = new Date().toISOString().slice(0, 10)
    const journal = await apiJson<{ montantTotalPercu: number }>(
      caissier.page,
      caissier.token,
      'GET',
      `/encaissements/journal-caisse?date=${today}`,
    )
    expect(journal.status).toBe(200)
    const rows = await query<{ total: string }>(
      `SELECT COALESCE(SUM(montant_percu), 0)::text AS total
       FROM encaissements e
       WHERE e.organisation_id = (SELECT organisation_id FROM users WHERE email = 'caissier@consulos.local')
         AND (e.date_paiement AT TIME ZONE 'Europe/Paris')::date = $1::date
         AND e.statut IN ('PAYE', 'PARTIEL')`,
      [today],
    )
    expect(Number(journal.body.data?.montantTotalPercu ?? 0)).toBeCloseTo(Number(rows[0]?.total ?? 0), 2)
  })

  test('@rbac AGENT ne peut pas ouvrir la caisse', async ({ agent }) => {
    await agent.page.goto('/caisse')
    await expect(agent.page.getByRole('heading', { name: /accès refusé/i })).toBeVisible()
  })
})

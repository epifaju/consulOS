import { test, expect } from '../../fixtures/auth.fixture'
import { apiJson, uniqueLabel } from '../../fixtures/api.fixture'
import { query } from '../../fixtures/db.fixture'
import { clickStable } from '../../helpers/click'

test.describe('Rendez-vous', () => {
  test('@smoke l’agenda s’affiche et la navigation de semaine change la période', async ({ accueil }) => {
    await accueil.page.goto('/rendezvous')
    await expect(accueil.page.getByRole('heading', { name: /agenda/i })).toBeVisible()
    const label = accueil.page.getByTestId('rdv-week-label')
    const before = await label.innerText()
    await clickStable(accueil.page.getByTestId('rdv-week-next'))
    await expect(label).not.toHaveText(before)
    await clickStable(accueil.page.getByTestId('rdv-week-prev'))
    await expect(label).toHaveText(before)
  })

  test('la modale de création s’ouvre en trois étapes', async ({ accueil }) => {
    await accueil.page.goto('/rendezvous')
    await clickStable(accueil.page.getByTestId('rdv-btn-new'))
    await expect(accueil.page.getByRole('heading', { name: /nouveau rendez-vous/i })).toBeVisible()
    await expect(accueil.page.getByText(/date & créneau|date & slot/i)).toBeVisible()
  })

  test('@critical un rendez-vous créé passe à PRESENT et l’API refuse une transition incohérente', async ({ accueil }) => {
    const nom = uniqueLabel('Rdv')
    const inserted = await query<{ id: string }>(
      `INSERT INTO usagers (organisation_id, numero, nom, prenom, nationalite, type_usager, actif)
       SELECT id, $1, $2, 'Awa', 'GNB', 'DIASPORA', true FROM organisations WHERE code = 'GNB-FR'
       RETURNING id::text`,
      [`GNB-2099-${Date.now().toString().slice(-5)}`, nom],
    )
    const usager = { id: inserted[0]?.id ?? '', nom }
    const base = new Date()
    base.setDate(base.getDate() + ((8 - base.getDay()) % 7 || 7))
    let created: Awaited<ReturnType<typeof apiJson<{ id: string; statut: string }>>> | null = null
    for (let slot = 0; slot < 24; slot += 1) {
      const when = new Date(base)
      when.setHours(8 + Math.floor(slot / 4), (slot % 4) * 15, 0, 0)
      const attempt = await apiJson<{ id: string; statut: string }>(accueil.page, accueil.token, 'POST', '/rendezvous', {
        usagerId: usager.id,
        dateHeure: when.toISOString(),
        dureeMinutes: 30,
        notes: `E2E rendez-vous ${slot}`,
      })
      if (attempt.status < 300) {
        created = attempt
        break
      }
      if (attempt.status !== 409) {
        expect(attempt.status, JSON.stringify(attempt.body)).toBeLessThan(300)
      }
    }
    expect(created, 'aucun créneau libre trouvé').toBeTruthy()
    const id = created!.body.data?.id
    expect(id).toBeTruthy()
    const present = await apiJson(accueil.page, accueil.token, 'POST', `/rendezvous/${id}/statut`, { statut: 'PRESENT' })
    expect(present.status).toBeLessThan(300)
    const illegal = await apiJson(accueil.page, accueil.token, 'POST', `/rendezvous/${id}/statut`, { statut: 'CONFIRME' })
    expect(illegal.status).toBeGreaterThanOrEqual(400)

    await accueil.page.goto('/rendezvous')
    await clickStable(accueil.page.getByTestId('rdv-week-next'))
    await expect(accueil.page.getByText(/Awa R\./).first()).toBeVisible()
  })

  test('@rbac CAISSIER ne voit pas l’agenda', async ({ caissier }) => {
    await caissier.page.goto('/rendezvous')
    await expect(caissier.page.getByRole('heading', { name: /accès refusé/i })).toBeVisible()
  })
})

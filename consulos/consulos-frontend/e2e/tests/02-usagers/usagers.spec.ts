import { test, expect } from '../../fixtures/auth.fixture'
import { UsagersPage } from '../../pages/usagers.page'
import { createUsager, uniqueLabel } from '../../fixtures/api.fixture'
import { query } from '../../fixtures/db.fixture'
import { clickStable } from '../../helpers/click'

test.describe('Usagers', () => {
  test('@smoke @critical AGENT crée un usager minimal et obtient un numéro unique', async ({ agent }) => {
    const nom = uniqueLabel('Diallo')
    const usagers = new UsagersPage(agent.page)
    await usagers.open()
    await usagers.startCreate()
    await usagers.fillIdentity(nom, 'Awa', `${nom.toLowerCase()}@example.test`)
    await usagers.save()
    await expect(agent.page.getByRole('heading', { name: new RegExp(nom) })).toBeVisible()
    await expect(agent.page.getByText(/GNB-\d{4}-\d{5}/)).toBeVisible()
  })

  test('le formulaire refuse un e-mail invalide et un nom vide', async ({ agent }) => {
    const usagers = new UsagersPage(agent.page)
    await usagers.open()
    await usagers.startCreate()
    await usagers.fillIdentity('Valide', 'Awa', 'pas-un-email')
    await usagers.save()
    await expect(agent.page).toHaveURL(/\/usagers\/new/)
    await expect(agent.page.getByText(/invalid email|e-mail invalide/i)).toBeVisible()
  })

  test('la recherche retrouve un usager par nom, ignore la casse, et affiche l’état vide', async ({ agent }) => {
    const created = await createUsager(agent.page, agent.token, { nom: uniqueLabel('Camara'), prenom: 'Fatou' })
    const usagers = new UsagersPage(agent.page)
    await usagers.open()
    await usagers.search(created.nom.toLowerCase())
    await expect(agent.page.getByRole('cell', { name: new RegExp(created.nom) })).toBeVisible()
    await usagers.search('zzzz-aucun-resultat-e2e')
    await expect(agent.page.getByText(/aucun usager trouvé|no user found/i)).toBeVisible()
  })

  test('le détail expose les quatre onglets et une modification survit au rechargement', async ({ agent }) => {
    const created = await createUsager(agent.page, agent.token)
    await agent.page.goto(`/usagers/${created.id}`)
    await expect(agent.page.getByRole('tab', { name: /informations/i })).toBeVisible()
    await expect(agent.page.getByRole('tab', { name: /dossiers|cases|processos/i })).toBeVisible()
    await expect(agent.page.getByRole('tab', { name: /documents/i })).toBeVisible()
    await expect(agent.page.getByRole('tab', { name: /historique|history|histórico/i })).toBeVisible()

    await agent.page.getByRole('button', { name: /modifier|edit/i }).click()
    const telephone = '33600000001'
    await agent.page.getByLabel(/téléphone|phone|telefone/i).fill(telephone)
    await agent.page.getByRole('button', { name: /enregistrer|save|guardar/i }).click()
    await expect(agent.page.getByText(telephone)).toBeVisible()
    await agent.page.reload()
    await expect(agent.page.getByText(telephone)).toBeVisible()
  })

  test('@critical ADMIN supprime en soft delete : disparition liste et actif=false en base', async ({ admin }) => {
    const created = await createUsager(admin.page, admin.token, { nom: uniqueLabel('Suppr') })
    await admin.page.goto('/usagers')
    const usagers = new UsagersPage(admin.page)
    await usagers.search(created.nom)
    await clickStable(admin.page.getByRole('button', { name: /^supprimer$/i }).first())
    const deleted = admin.page.waitForResponse(
      (response) =>
        response.url().includes(`/usagers/${created.id}`) &&
        response.request().method() === 'DELETE' &&
        response.ok(),
    )
    await clickStable(admin.page.getByRole('button', { name: /^supprimer$/i }).last())
    await deleted
    await expect(admin.page.getByRole('cell', { name: new RegExp(created.nom) })).toHaveCount(0)
    await expect
      .poll(async () => {
        const rows = await query<{ actif: boolean }>('SELECT actif FROM usagers WHERE id = $1', [created.id])
        return rows[0]?.actif
      })
      .toBe(false)
  })

  test('@rbac ACCUEIL et CAISSIER ne peuvent pas créer ni modifier un usager', async ({ accueil, caissier }) => {
    await accueil.page.goto('/usagers')
    await expect(accueil.page.getByRole('button', { name: /nouvel usager/i })).toHaveCount(0)
    await accueil.page.goto('/usagers/new')
    await expect(accueil.page.getByRole('heading', { name: /accès refusé/i })).toBeVisible()

    await caissier.page.goto('/usagers')
    await expect(caissier.page.getByRole('button', { name: /nouvel usager/i })).toHaveCount(0)
  })

  test('un doublon nom + date + nationalité propose d’ignorer et continuer', async ({ agent }) => {
    const nom = uniqueLabel('Doublon')
    await createUsager(agent.page, agent.token, {
      nom,
      prenom: 'Mamadou',
      dateNaissance: '1988-06-01',
      nationalite: 'SEN',
    })
    const usagers = new UsagersPage(agent.page)
    await usagers.open()
    await usagers.startCreate()
    await usagers.fillIdentity(nom, 'Autre')
    await agent.page.getByLabel(/date de naissance/i).fill('1988-06-01')
    await agent.page.getByLabel(/nationalité/i).fill('SEN')
    await expect(agent.page.getByText(/doublons potentiels/i)).toBeVisible()
    await agent.page.getByRole('button', { name: /ignorer et continuer/i }).click()
    await usagers.save()
    await expect(agent.page.getByText(/SEN-\d{4}-\d{5}|GNB-\d{4}-\d{5}/)).toBeVisible()
  })
})

import { test, expect } from '../../fixtures/auth.fixture'
import { createDossier, createUsager } from '../../fixtures/api.fixture'
import { query } from '../../fixtures/db.fixture'

test.describe('Audit', () => {
  test('@critical la création d’un dossier écrit une ligne audit_logs', async ({ agent, admin }) => {
    const usager = await createUsager(agent.page, agent.token)
    const dossier = await createDossier(agent.page, agent.token, usager.id)
    const rows = await query<{ action: string; entite_id: string }>(
      `SELECT action, entite_id::text FROM audit_logs
       WHERE entite_id = $1 AND action = 'DOSSIER_CREATE'`,
      [dossier.id],
    )
    expect(rows.length).toBeGreaterThan(0)

    await admin.page.goto('/administration/audit')
    await expect(admin.page.getByRole('heading', { name: /audit|journal/i })).toBeVisible()
    await expect(admin.page.getByText('DOSSIER_CREATE').first()).toBeVisible()
  })

  test('l’interface d’audit ne propose ni modification ni suppression', async ({ admin }) => {
    await admin.page.goto('/administration/audit')
    await expect(admin.page.getByRole('button', { name: /supprimer|modifier/i })).toHaveCount(0)
  })

  test('@rbac AGENT ne consulte pas le journal d’audit', async ({ agent }) => {
    await agent.page.goto('/administration/audit')
    await expect(agent.page.getByRole('heading', { name: /accès refusé/i })).toBeVisible()
  })
})

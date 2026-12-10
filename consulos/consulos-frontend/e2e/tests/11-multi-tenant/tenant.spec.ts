import { test, expect } from '../../fixtures/auth.fixture'
import { apiJson, createUsager, uniqueLabel } from '../../fixtures/api.fixture'

test.describe('Isolation multi-tenant', () => {
  test('@critical un usager de GNB-FR est invisible pour SEN-FR, y compris par UUID', async ({ agent, senAgent }) => {
    const usager = await createUsager(agent.page, agent.token, { nom: uniqueLabel('Isole') })
    const search = await apiJson<unknown[]>(senAgent.page, senAgent.token, 'GET', `/usagers/search?q=${usager.nom}`)
    expect(search.status).toBe(200)
    expect(JSON.stringify(search.body.data ?? [])).not.toContain(usager.id)

    const byId = await apiJson(senAgent.page, senAgent.token, 'GET', `/usagers/${usager.id}`)
    expect(byId.status).toBe(404)

    const update = await apiJson(senAgent.page, senAgent.token, 'PUT', `/usagers/${usager.id}`, {
      nom: 'Pirate',
      prenom: 'Pirate',
    })
    expect(update.status).toBe(404)

    const remove = await apiJson(senAgent.page, senAgent.token, 'DELETE', `/usagers/${usager.id}`)
    expect([403, 404]).toContain(remove.status)
  })

  test('la recherche SEN-FR ne remonte pas les dossiers GNB-FR', async ({ agent, senAgent }) => {
    const usager = await createUsager(agent.page, agent.token, { nom: uniqueLabel('Cross') })
    await senAgent.page.goto('/usagers')
    await senAgent.page.getByPlaceholder(/rechercher par nom/i).fill(usager.nom)
    await expect(senAgent.page.getByRole('cell', { name: new RegExp(usager.nom) })).toHaveCount(0)
  })
})

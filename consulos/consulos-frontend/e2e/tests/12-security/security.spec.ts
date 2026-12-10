import { createHmac } from 'node:crypto'
import fs from 'node:fs'
import path from 'node:path'
import { test, expect } from '../../fixtures/auth.fixture'
import { apiJson, createUsager, uniqueLabel } from '../../fixtures/api.fixture'
import { API_URL } from '../../helpers/env'
import { query } from '../../fixtures/db.fixture'

function b64url(value: string): string {
  return Buffer.from(value).toString('base64url')
}

test.describe('Sécurité', () => {
  test('@security un nom contenant une balise ne s’exécute pas', async ({ agent }) => {
    const payload = `<img src=x onerror="window.__xss=1">`
    const usager = await createUsager(agent.page, agent.token, { nom: `${uniqueLabel('Xss')}${payload}` })
    const dialogs: string[] = []
    agent.page.on('dialog', (dialog) => {
      dialogs.push(dialog.message())
      void dialog.dismiss()
    })
    await agent.page.goto(`/usagers/${usager.id}`)
    const executed = await agent.page.evaluate(() => (window as unknown as { __xss?: number }).__xss)
    expect(executed).toBeUndefined()
    expect(dialogs).toEqual([])
    await expect(agent.page.getByRole('heading', { name: /onerror/i })).toBeVisible()
  })

  test('@security une injection SQL dans la recherche ne provoque pas d’erreur 500', async ({ agent }) => {
    const response = await apiJson(agent.page, agent.token, 'GET', `/usagers/search?q=${encodeURIComponent(`' OR 1=1 --`)}`)
    expect(response.status).toBeLessThan(500)
    const tables = await query<{ ok: string }>(`SELECT 'users' AS ok FROM users LIMIT 1`)
    expect(tables[0]?.ok).toBe('users')
  })

  test('@security un JWT altéré, absent, ou signé HS256 avec la clé publique est refusé', async ({ request }) => {
    const missing = await request.get(`${API_URL}/usagers`)
    expect(missing.status()).toBe(401)

    const forged = await request.get(`${API_URL}/usagers`, {
      headers: { Authorization: 'Bearer eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJ4In0.signature' },
    })
    expect(forged.status()).toBe(401)

    const publicKeyPath = path.resolve(process.cwd(), '../../secrets/jwt-public.pem')
    if (fs.existsSync(publicKeyPath)) {
      const header = b64url(JSON.stringify({ alg: 'HS256', typ: 'JWT' }))
      const body = b64url(JSON.stringify({ sub: 'admin@consulos.local', role: 'ROLE_ADMIN', exp: Math.floor(Date.now() / 1000) + 600 }))
      const key = fs.readFileSync(publicKeyPath)
      const signature = createHmac('sha256', key).update(`${header}.${body}`).digest('base64url')
      const confused = await request.get(`${API_URL}/usagers`, {
        headers: { Authorization: `Bearer ${header}.${body}.${signature}` },
      })
      expect(confused.status()).toBe(401)
    }
  })

  test('@security une origine inconnue n’est pas reflétée par CORS', async ({ request }) => {
    const response = await request.fetch(`${API_URL}/auth/login`, {
      method: 'OPTIONS',
      headers: {
        Origin: 'http://evil.example',
        'Access-Control-Request-Method': 'POST',
      },
    })
    expect(response.headers()['access-control-allow-origin'] ?? '').not.toBe('http://evil.example')
  })

  test('@security les en-têtes X-Content-Type-Options et X-Frame-Options sont présents', async ({ request }) => {
    const response = await request.get(`${API_URL}/actuator/health`)
    expect(response.headers()['x-content-type-options']).toBe('nosniff')
    expect(response.headers()['x-frame-options']?.toLowerCase()).toMatch(/deny|sameorigin/)
  })
})

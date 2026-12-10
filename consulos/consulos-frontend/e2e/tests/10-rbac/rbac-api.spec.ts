import { test, expect } from '../../fixtures/auth.fixture'
import { apiSend } from '../../fixtures/api.fixture'
import type { Session } from '../../fixtures/auth.fixture'

const MISSING = '00000000-0000-4000-8000-000000000099'

type Check = { method: string; path: string; allowed: boolean }

const matrix: Record<'agent' | 'superviseur' | 'caissier' | 'accueil' | 'admin', Check[]> = {
  accueil: [
    { method: 'GET', path: '/usagers', allowed: false },
    { method: 'GET', path: '/usagers/search?q=ab', allowed: true },
    { method: 'GET', path: '/rendezvous', allowed: true },
    { method: 'GET', path: '/encaissements', allowed: false },
    { method: 'GET', path: '/reporting/mensuel', allowed: false },
  ],
  caissier: [
    { method: 'GET', path: '/usagers', allowed: true },
    { method: 'POST', path: '/dossiers', allowed: false },
    { method: 'GET', path: '/rendezvous', allowed: false },
    { method: 'GET', path: '/encaissements', allowed: true },
    { method: 'DELETE', path: `/documents/${MISSING}`, allowed: false },
  ],
  agent: [
    { method: 'GET', path: '/dossiers', allowed: true },
    { method: 'GET', path: '/encaissements', allowed: false },
    { method: 'GET', path: '/dashboard/stats', allowed: false },
    { method: 'GET', path: '/admin/users', allowed: false },
  ],
  superviseur: [
    { method: 'GET', path: '/dashboard/stats', allowed: true },
    { method: 'GET', path: '/reporting/mensuel', allowed: true },
    { method: 'GET', path: '/audit/logs', allowed: false },
    { method: 'GET', path: '/admin/users', allowed: false },
  ],
  admin: [
    { method: 'GET', path: '/admin/users', allowed: true },
    { method: 'GET', path: '/audit/logs', allowed: true },
    { method: 'DELETE', path: `/documents/${MISSING}`, allowed: true },
  ],
}

async function assertMatrix(session: Session, checks: Check[]): Promise<void> {
  for (const check of checks) {
    await test.step(`${check.method} ${check.path}`, async () => {
      const response = await apiSend(
        session.page,
        session.token,
        check.method,
        check.path,
        check.method === 'POST'
          ? { usagerId: MISSING, typeServiceId: MISSING, priorite: 'NORMALE' }
          : undefined,
      )
      if (check.allowed) {
        expect(response.status(), check.path).not.toBe(403)
        expect(response.status(), check.path).not.toBe(401)
      } else {
        expect(response.status(), check.path).toBe(403)
      }
    })
  }
}

test.describe('Matrice RBAC API', () => {
  test('@rbac ACCUEIL', async ({ accueil }) => assertMatrix(accueil, matrix.accueil))
  test('@rbac CAISSIER', async ({ caissier }) => assertMatrix(caissier, matrix.caissier))
  test('@rbac AGENT', async ({ agent }) => assertMatrix(agent, matrix.agent))
  test('@rbac SUPERVISEUR', async ({ superviseur }) => assertMatrix(superviseur, matrix.superviseur))
  test('@rbac ADMIN', async ({ admin }) => assertMatrix(admin, matrix.admin))
})

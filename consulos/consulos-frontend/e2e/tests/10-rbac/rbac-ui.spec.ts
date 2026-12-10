import { test, expect } from '../../fixtures/auth.fixture'
import type { Session } from '../../fixtures/auth.fixture'

const routes = [
  { path: '/usagers', roles: ['admin', 'superviseur', 'agent', 'caissier', 'accueil'] },
  { path: '/dossiers', roles: ['admin', 'superviseur', 'agent', 'caissier', 'accueil'] },
  { path: '/rendezvous', roles: ['admin', 'superviseur', 'agent', 'accueil'] },
  { path: '/documents', roles: ['admin', 'superviseur', 'agent', 'caissier'] },
  { path: '/caisse', roles: ['admin', 'superviseur', 'caissier'] },
  { path: '/reporting', roles: ['admin', 'superviseur'] },
  { path: '/administration/users', roles: ['admin'] },
]

async function assertRoutes(role: string, session: Session): Promise<void> {
  for (const route of routes) {
    await test.step(route.path, async () => {
      await session.page.goto(route.path)
      await expect(session.page).not.toHaveURL(/\/login/)
      if (route.roles.includes(role)) {
        await expect(session.page.getByRole('heading', { name: /accès refusé/i })).toHaveCount(0)
      } else {
        await expect(session.page.getByRole('heading', { name: /accès refusé/i })).toBeVisible()
      }
    })
  }
}

test.describe('Matrice RBAC écrans', () => {
  test('@rbac écrans ADMIN', async ({ admin }) => assertRoutes('admin', admin))
  test('@rbac écrans SUPERVISEUR', async ({ superviseur }) => assertRoutes('superviseur', superviseur))
  test('@rbac écrans AGENT', async ({ agent }) => assertRoutes('agent', agent))
  test('@rbac écrans CAISSIER', async ({ caissier }) => assertRoutes('caissier', caissier))
  test('@rbac écrans ACCUEIL', async ({ accueil }) => assertRoutes('accueil', accueil))
})

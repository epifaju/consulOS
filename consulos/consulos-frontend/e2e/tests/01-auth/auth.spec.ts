import { test, expect } from '@playwright/test'
import { LoginPage } from '../../pages/login.page'
import { ShellPage } from '../../pages/shell.page'
import { uniqueForwardedFor } from '../../helpers/env'
import { USERS } from '../../helpers/users'

test.beforeEach(async ({ context }) => {
  await context.setExtraHTTPHeaders({ 'X-Forwarded-For': uniqueForwardedFor() })
})

test.describe('Connexion', () => {
  test('@smoke @critical ADMIN est redirigé vers l’administration', async ({ page }) => {
    const login = new LoginPage(page)
    await login.open()
    await login.submit(USERS.admin.email, USERS.admin.password)
    await expect(page).toHaveURL(/\/administration/)
    await expect(page.getByRole('heading', { name: /gestion des agents|agent management|gestão dos agentes/i })).toBeVisible()
  })

  test('@critical AGENT, SUPERVISEUR, CAISSIER et ACCUEIL arrivent sur leur espace', async ({ page }) => {
    const expectations: Array<{ email: string; password: string; url: RegExp }> = [
      { ...USERS.agent, url: /\/$/ },
      { ...USERS.superviseur, url: /\/$/ },
      { ...USERS.caissier, url: /\/caisse/ },
      { ...USERS.accueil, url: /\/$/ },
    ]
    for (const user of expectations) {
      await page.context().setExtraHTTPHeaders({ 'X-Forwarded-For': uniqueForwardedFor() })
      const login = new LoginPage(page)
      await login.open()
      await login.submit(user.email, user.password)
      await expect(page).toHaveURL(user.url)
      await new ShellPage(page).logout()
    }
  })

  test('un mot de passe incorrect et un e-mail inconnu affichent le même message', async ({ page }) => {
    const login = new LoginPage(page)
    await login.open()
    await login.submit(USERS.agent.email, 'Mauvais123!')
    await expect(page.getByRole('alert')).toHaveText(/email ou mot de passe incorrect/i)
    await expect(page).toHaveURL(/\/login/)

    await page.context().setExtraHTTPHeaders({ 'X-Forwarded-For': uniqueForwardedFor() })
    await login.submit('inconnu@consulos.local', 'Mauvais123!')
    await expect(page.getByRole('alert')).toHaveText(/email ou mot de passe incorrect/i)
  })

  test('un e-mail invalide et des champs vides restent sur le formulaire', async ({ page }) => {
    const login = new LoginPage(page)
    await login.open()
    await login.submit('pas-un-email', 'court')
    await expect(page).toHaveURL(/\/login/)
    await expect(page.getByText(/invalid email|e-mail invalide/i)).toBeVisible()
    await expect(page.getByText(/at least 8|au moins 8/i)).toBeVisible()
  })

  test('un compte inactif affiche un message dédié', async ({ page }) => {
    const login = new LoginPage(page)
    await login.open()
    await login.submit(USERS.inactive.email, USERS.inactive.password)
    await expect(page.getByRole('alert')).toHaveText(/compte est inactif/i)
    await expect(page).toHaveURL(/\/login/)
  })

  test('@critical une route protégée mémorise returnUrl puis y revient', async ({ page }) => {
    await page.goto('/dossiers')
    await expect(page).toHaveURL(/\/login\?returnUrl=/)
    const login = new LoginPage(page)
    await login.submit(USERS.agent.email, USERS.agent.password)
    await expect(page).toHaveURL(/\/dossiers/)
  })

  test('@critical la déconnexion supprime la session et le retour arrière ne réaffiche pas les données', async ({ page }) => {
    const login = new LoginPage(page)
    const shell = new ShellPage(page)
    await login.open()
    await login.submit(USERS.agent.email, USERS.agent.password)
    await expect(page.getByTestId('user-menu')).toBeVisible()
    await shell.logout()

    const storage = await page.evaluate(() => JSON.stringify(localStorage) + JSON.stringify(sessionStorage))
    expect(storage).not.toContain('eyJ')
    await page.goBack()
    await expect(page.getByTestId('user-menu')).toHaveCount(0)
    await page.goto('/usagers')
    await expect(page).toHaveURL(/\/login/)
  })

  test('le cookie refresh est httpOnly SameSite=Strict et le jeton n’est pas dans le stockage web', async ({ page }) => {
    const login = new LoginPage(page)
    await login.open()
    const loginResponsePromise = page.waitForResponse(
      (response) => response.url().includes('/api/v1/auth/login') && response.request().method() === 'POST',
    )
    await login.submit(USERS.superviseur.email, USERS.superviseur.password)
    const loginResponse = await loginResponsePromise
    await expect(page).not.toHaveURL(/\/login/)
    const setCookieHeader = (await loginResponse.headerValues('set-cookie')).join('\n')
    expect(setCookieHeader).toMatch(/consulos_refresh=/i)
    expect(setCookieHeader).toMatch(/HttpOnly/i)
    expect(setCookieHeader).toMatch(/SameSite=Strict/i)
    const cookies = await page.context().cookies([
      page.url(),
      new URL('/api/v1/auth/refresh', page.url()).toString(),
    ])
    const refresh = cookies.find((cookie) => cookie.name === 'consulos_refresh')
    expect(refresh).toBeTruthy()
    expect(refresh?.httpOnly).toBe(true)
    const storage = await page.evaluate(() => JSON.stringify(localStorage) + JSON.stringify(sessionStorage))
    expect(storage).not.toContain('eyJ')
    expect(storage).not.toContain('accessToken')
  })

  test('un access token rejeté déclenche un refresh silencieux puis rejoue la requête', async ({ page }) => {
    const login = new LoginPage(page)
    const shell = new ShellPage(page)
    await login.open()
    await login.submit(USERS.agent.email, USERS.agent.password)
    await expect(page.getByTestId('user-menu')).toBeVisible()

    let rejectedOnce = false
    await page.route('**/api/v1/usagers**', async (route) => {
      if (!rejectedOnce && route.request().method() === 'GET' && !route.request().url().includes('/search')) {
        rejectedOnce = true
        await route.fulfill({
          status: 401,
          contentType: 'application/json',
          body: JSON.stringify({ success: false, errorCode: 'UNAUTHORIZED', message: 'expired' }),
        })
        return
      }
      await route.continue()
    })

    const refresh = page.waitForResponse((response) => response.url().includes('/auth/refresh') && response.ok())
    await shell.openNav(/^usagers$/i)
    await refresh
    await expect(page).toHaveURL(/\/usagers/)
    await expect(page.getByRole('heading', { name: /usagers/i })).toBeVisible()
    expect(rejectedOnce).toBe(true)
  })

  test('un refresh refusé déconnecte et renvoie vers /login', async ({ page }) => {
    const login = new LoginPage(page)
    const shell = new ShellPage(page)
    await login.open()
    await login.submit(USERS.agent.email, USERS.agent.password)
    await expect(page.getByTestId('user-menu')).toBeVisible()

    await page.route('**/api/v1/auth/refresh', async (route) => {
      await route.fulfill({
        status: 401,
        contentType: 'application/json',
        body: JSON.stringify({ success: false, errorCode: 'INVALID_REFRESH' }),
      })
    })
    await page.route('**/api/v1/dossiers**', async (route) => {
      if (route.request().method() === 'GET') {
        await route.fulfill({
          status: 401,
          contentType: 'application/json',
          body: JSON.stringify({ success: false }),
        })
        return
      }
      await route.continue()
    })
    await shell.openNav(/dossiers/i)
    await expect(page).toHaveURL(/\/login/)
  })
})

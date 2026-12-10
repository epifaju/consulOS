import { test as base, expect, type Browser, type Page, type ViewportSize } from '@playwright/test'
import { uniqueForwardedFor } from '../helpers/env'
import { USERS, type RoleKey } from '../helpers/users'

export type Session = {
  page: Page
  token: string
  email: string
  role: string
}

type DeviceOptions = {
  viewport: ViewportSize | null
  isMobile: boolean
  hasTouch: boolean
  deviceScaleFactor: number
  userAgent: string
}

async function openSession(browser: Browser, role: RoleKey, device: DeviceOptions): Promise<Session> {
  const context = await browser.newContext({
    locale: 'fr-FR',
    timezoneId: 'Europe/Paris',
    viewport: device.viewport ?? undefined,
    isMobile: device.isMobile,
    hasTouch: device.hasTouch,
    deviceScaleFactor: device.deviceScaleFactor,
    userAgent: device.userAgent,
    extraHTTPHeaders: { 'X-Forwarded-For': uniqueForwardedFor() },
  })
  const page = await context.newPage()
  const user = USERS[role]
  const response = await page.request.post('/api/v1/auth/login', {
    data: { email: user.email, password: user.password },
  })
  if (!response.ok()) {
    const body = await response.text()
    await context.close()
    throw new Error(`Connexion ${user.email} échouée (${response.status()}): ${body}`)
  }
  const json = (await response.json()) as { data: { accessToken: string } }
  await page.goto('/')
  // Sur mobile/tablette la sidebar est repliée : le lien « Tableau de bord » n’est pas visible.
  await expect(page.getByTestId('user-menu')).toBeVisible({ timeout: 20_000 })
  const session: Session = {
    page,
    token: json.data.accessToken,
    email: user.email,
    role: user.role,
  }
  return session
}

type Fixtures = {
  admin: Session
  agent: Session
  superviseur: Session
  caissier: Session
  accueil: Session
  senAgent: Session
  senAdmin: Session
}

export const test = base.extend<Fixtures>({
  admin: async ({ browser, viewport, isMobile, hasTouch, deviceScaleFactor, userAgent }, use) => {
    const session = await openSession(browser, 'admin', {
      viewport,
      isMobile,
      hasTouch,
      deviceScaleFactor,
      userAgent,
    })
    await use(session)
    await session.page.context().close()
  },
  agent: async ({ browser, viewport, isMobile, hasTouch, deviceScaleFactor, userAgent }, use) => {
    const session = await openSession(browser, 'agent', {
      viewport,
      isMobile,
      hasTouch,
      deviceScaleFactor,
      userAgent,
    })
    await use(session)
    await session.page.context().close()
  },
  superviseur: async ({ browser, viewport, isMobile, hasTouch, deviceScaleFactor, userAgent }, use) => {
    const session = await openSession(browser, 'superviseur', {
      viewport,
      isMobile,
      hasTouch,
      deviceScaleFactor,
      userAgent,
    })
    await use(session)
    await session.page.context().close()
  },
  caissier: async ({ browser, viewport, isMobile, hasTouch, deviceScaleFactor, userAgent }, use) => {
    const session = await openSession(browser, 'caissier', {
      viewport,
      isMobile,
      hasTouch,
      deviceScaleFactor,
      userAgent,
    })
    await use(session)
    await session.page.context().close()
  },
  accueil: async ({ browser, viewport, isMobile, hasTouch, deviceScaleFactor, userAgent }, use) => {
    const session = await openSession(browser, 'accueil', {
      viewport,
      isMobile,
      hasTouch,
      deviceScaleFactor,
      userAgent,
    })
    await use(session)
    await session.page.context().close()
  },
  senAgent: async ({ browser, viewport, isMobile, hasTouch, deviceScaleFactor, userAgent }, use) => {
    const session = await openSession(browser, 'senAgent', {
      viewport,
      isMobile,
      hasTouch,
      deviceScaleFactor,
      userAgent,
    })
    await use(session)
    await session.page.context().close()
  },
  senAdmin: async ({ browser, viewport, isMobile, hasTouch, deviceScaleFactor, userAgent }, use) => {
    const session = await openSession(browser, 'senAdmin', {
      viewport,
      isMobile,
      hasTouch,
      deviceScaleFactor,
      userAgent,
    })
    await use(session)
    await session.page.context().close()
  },
})

export { expect }

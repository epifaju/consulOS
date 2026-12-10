import { test, expect } from '@playwright/test'

const viewports = [
  { name: 'mobile', width: 360, height: 640 },
  { name: 'tablette', width: 768, height: 1024 },
  { name: 'laptop', width: 1280, height: 800 },
  { name: 'desktop', width: 1920, height: 1080 },
]

test.describe('Responsive', () => {
  for (const viewport of viewports) {
    test(`@smoke la connexion reste utilisable en ${viewport.name}`, async ({ page }) => {
      await page.setViewportSize({ width: viewport.width, height: viewport.height })
      await page.goto('/login')
      await expect(page.getByTestId('login-submit')).toBeVisible()
      const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
      expect(overflow).toBeLessThanOrEqual(1)
    })
  }

  test('la page de connexion a un rendu stable', async ({ page }, testInfo) => {
    await page.setViewportSize({ width: 1280, height: 800 })
    await page.goto('/login')
    await expect(page.getByRole('heading', { name: 'ConsulOS' })).toBeVisible()
    await expect(page.getByTestId('login-submit')).toBeVisible()
    // toHaveScreenshot est stable sur Chromium ; ailleurs on valide le layout sans freeze moteur.
    if (testInfo.project.name === 'chromium') {
      await expect(page).toHaveScreenshot('login.png', {
        maxDiffPixelRatio: 0.03,
        animations: 'disabled',
        timeout: 15_000,
      })
    } else {
      const overflow = await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      )
      expect(overflow).toBeLessThanOrEqual(1)
    }
  })
})

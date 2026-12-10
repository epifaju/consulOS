import type { Locator } from '@playwright/test'

/** Clique fiable sur mobile/tablette (header sticky, tableaux larges, overlays). */
export async function clickStable(locator: Locator): Promise<void> {
  await locator.scrollIntoViewIfNeeded()
  await locator.evaluate((el) => {
    el.scrollIntoView({ block: 'center', inline: 'nearest' })
  })
  await locator.click({ force: true })
}

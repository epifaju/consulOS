import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { defineConfig, devices } from '@playwright/test'

const e2eDir = path.dirname(fileURLToPath(import.meta.url))
const frontendDir = path.resolve(e2eDir, '..')
const port = process.env.PLAYWRIGHT_PORT ?? '3011'
const baseURL = `http://127.0.0.1:${port}`

export default defineConfig({
  testDir: path.join(e2eDir, 'tests'),
  globalSetup: path.join(e2eDir, 'global-setup.ts'),
  globalTeardown: path.join(e2eDir, 'global-teardown.ts'),
  fullyParallel: true,
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 2 : 1,
  workers: process.env.CI ? 2 : 2,
  timeout: 90_000,
  expect: { timeout: 10_000 },
  outputDir: path.join(e2eDir, 'test-results'),
  reporter: [
    ['list'],
    ['html', { outputFolder: path.join(e2eDir, 'report'), open: 'never' }],
    ['junit', { outputFile: path.join(e2eDir, 'results', 'junit.xml') }],
    ['json', { outputFile: path.join(e2eDir, 'results', 'results.json') }],
  ],
  use: {
    baseURL,
    locale: 'fr-FR',
    timezoneId: 'Europe/Paris',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    actionTimeout: 10_000,
    navigationTimeout: 45_000,
  },
  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
    { name: 'firefox', use: { ...devices['Desktop Firefox'] } },
    { name: 'webkit', use: { ...devices['Desktop Safari'] } },
    { name: 'mobile-chrome', use: { ...devices['Pixel 7'] } },
    { name: 'tablet', use: { ...devices['iPad (gen 7)'] } },
  ],
  webServer: {
    command: `npx vite --port ${port} --strictPort --host 127.0.0.1`,
    cwd: frontendDir,
    url: baseURL,
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
  },
})

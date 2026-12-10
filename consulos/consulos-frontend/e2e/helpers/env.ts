export const API_URL = process.env.E2E_API_URL ?? 'http://127.0.0.1:8082/api/v1'
export const DB = {
  host: process.env.PGHOST ?? '127.0.0.1',
  port: Number(process.env.PGPORT ?? 5436),
  user: process.env.PGUSER ?? 'consulos',
  password: process.env.PGPASSWORD ?? 'consulos_dev_pass',
  database: process.env.PGDATABASE ?? 'consulos_dev',
}
export const MAIL_URL = process.env.E2E_MAIL_URL ?? 'http://127.0.0.1:8026'
export const PASSWORD = 'Admin1234!'

let ipCounter = Math.floor(Math.random() * 500)

/** IP distincte par session : le rate limit login est de 5 / 15 min / IP. */
export function uniqueForwardedFor(): string {
  ipCounter += 1
  const b = 10 + (ipCounter % 200)
  const c = (ipCounter * 13) % 250
  const d = (ipCounter * 29) % 250
  return `10.${b}.${c}.${d}`
}

import { PASSWORD } from './env'

export const USERS = {
  admin: { email: 'admin@consulos.local', password: PASSWORD, role: 'ROLE_ADMIN' },
  superviseur: { email: 'superviseur@consulos.local', password: PASSWORD, role: 'ROLE_SUPERVISEUR' },
  agent: { email: 'agent@consulos.local', password: PASSWORD, role: 'ROLE_AGENT' },
  caissier: { email: 'caissier@consulos.local', password: PASSWORD, role: 'ROLE_CAISSIER' },
  accueil: { email: 'accueil@consulos.local', password: PASSWORD, role: 'ROLE_ACCUEIL' },
  inactive: { email: 'inactive@consulos.local', password: PASSWORD, role: 'ROLE_AGENT' },
  senAdmin: { email: 'admin@sen.consulos.local', password: PASSWORD, role: 'ROLE_ADMIN' },
  senAgent: { email: 'agent@sen.consulos.local', password: PASSWORD, role: 'ROLE_AGENT' },
  reseau: { email: 'reseau@consulos.local', password: PASSWORD, role: 'ROLE_ADMIN_RESEAU' },
} as const

export type RoleKey = keyof typeof USERS

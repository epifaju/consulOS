import type { APIResponse, Page } from '@playwright/test'

export type ApiEnvelope<T> = {
  success?: boolean
  data?: T
  message?: string
  errorCode?: string
}

export async function apiSend(
  page: Page,
  token: string,
  method: string,
  path: string,
  data?: unknown,
): Promise<APIResponse> {
  return page.request.fetch(`/api/v1${path}`, {
    method,
    data,
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/json',
    },
  })
}

export async function apiJson<T>(
  page: Page,
  token: string,
  method: string,
  path: string,
  data?: unknown,
): Promise<{ status: number; body: ApiEnvelope<T> }> {
  const response = await apiSend(page, token, method, path, data)
  const text = await response.text()
  const body = text ? (JSON.parse(text) as ApiEnvelope<T>) : {}
  return { status: response.status(), body }
}

export function uniqueLabel(prefix: string): string {
  return `${prefix}${Date.now().toString(36)}${Math.floor(Math.random() * 9999)}`
}

export type CreatedUsager = {
  id: string
  numero: string
  nom: string
  prenom: string
}

export async function createUsager(
  page: Page,
  token: string,
  overrides: Record<string, unknown> = {},
): Promise<CreatedUsager> {
  const nom = (overrides.nom as string | undefined) ?? uniqueLabel('Nom')
  const prenom = (overrides.prenom as string | undefined) ?? 'Awa'
  const { status, body } = await apiJson<{ usager: CreatedUsager }>(page, token, 'POST', '/usagers', {
    nom,
    prenom,
    typeUsager: 'DIASPORA',
    nationalite: 'GNB',
    dateNaissance: '1991-04-12',
    email: `${uniqueLabel('u').toLowerCase()}@example.test`,
    ...overrides,
  })
  if (status !== 201 && status !== 200) {
    throw new Error(`Création usager ${status}: ${JSON.stringify(body)}`)
  }
  const usager = body.data?.usager
  if (!usager?.id) {
    throw new Error(`Réponse usager inattendue: ${JSON.stringify(body)}`)
  }
  return usager
}

export async function firstTypeServiceId(page: Page, token: string): Promise<string> {
  const { status, body } = await apiJson<Array<{ id: string }>>(page, token, 'GET', '/types-service')
  if (status !== 200 || !body.data?.[0]?.id) {
    throw new Error(`Types de service indisponibles: ${status} ${JSON.stringify(body)}`)
  }
  return body.data[0].id
}

export async function createDossier(
  page: Page,
  token: string,
  usagerId: string,
): Promise<{ id: string; reference: string; statut: string }> {
  const typeServiceId = await firstTypeServiceId(page, token)
  const { status, body } = await apiJson<{ id: string; reference: string; statut: string }>(
    page,
    token,
    'POST',
    '/dossiers',
    { usagerId, typeServiceId, priorite: 'NORMALE' },
  )
  if ((status !== 201 && status !== 200) || !body.data?.id) {
    throw new Error(`Création dossier ${status}: ${JSON.stringify(body)}`)
  }
  return body.data
}

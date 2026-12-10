import { MAIL_URL } from '../helpers/env'

export type MailHit = { subject: string; body: string; to: string }

async function readJson(url: string): Promise<unknown | null> {
  try {
    const response = await fetch(url)
    if (!response.ok) return null
    return await response.json()
  } catch {
    return null
  }
}

export async function findEmails(recipientIncludes: string): Promise<MailHit[]> {
  const hits: MailHit[] = []

  const mailhog = (await readJson(`${MAIL_URL}/api/v2/messages`)) as { items?: Array<{ Content?: { Headers?: Record<string, string[]>; Body?: string } }> } | null
  for (const item of mailhog?.items ?? []) {
    const headers = item.Content?.Headers
    hits.push({
      subject: headers?.Subject?.[0] ?? '',
      to: headers?.To?.[0] ?? '',
      body: item.Content?.Body ?? '',
    })
  }

  const mailpit = (await readJson(`${MAIL_URL}/api/v1/messages`)) as {
    messages?: Array<{ ID?: string; Subject?: string; To?: Array<{ Address?: string }> }>
  } | null
  for (const item of mailpit?.messages ?? []) {
    const detail = (await readJson(`${MAIL_URL}/api/v1/message/${item.ID}`)) as { Text?: string; HTML?: string } | null
    hits.push({
      subject: item.Subject ?? '',
      to: (item.To ?? []).map((entry) => entry.Address ?? '').join(','),
      body: detail?.Text || detail?.HTML || '',
    })
  }

  return hits.filter((hit) => `${hit.to} ${hit.subject} ${hit.body}`.toLowerCase().includes(recipientIncludes.toLowerCase()))
}

import { describe, expect, it } from 'vitest'
import {
  fileTicketCreateSchema,
  parseFileTicketWsEvent,
  prioriteNiveau,
  toFileTicketCreateRequest,
} from '@/types/fileAttente'

describe('prioriteNiveau', () => {
  it('dérive les badges UI sans enums API', () => {
    expect(prioriteNiveau(0)).toBe('NORMALE')
    expect(prioriteNiveau(49)).toBe('NORMALE')
    expect(prioriteNiveau(50)).toBe('HAUTE')
    expect(prioriteNiveau(79)).toBe('HAUTE')
    expect(prioriteNiveau(80)).toBe('URGENTE')
    expect(prioriteNiveau(100)).toBe('URGENTE')
  })
})

describe('toFileTicketCreateRequest', () => {
  it('envoie typeService et mappe l’alias motif', () => {
    const fromType = toFileTicketCreateRequest(
      fileTicketCreateSchema.parse({ typeService: 'Visa', priorite: 0 }),
    )
    expect(fromType).toEqual({
      usagerId: undefined,
      rdvId: undefined,
      typeService: 'Visa',
      priorite: 0,
      guichetCible: undefined,
      nomAffiche: undefined,
    })

    const fromMotif = toFileTicketCreateRequest(
      fileTicketCreateSchema.parse({ motif: 'CNI' }),
    )
    expect(fromMotif.typeService).toBe('CNI')
    expect(fromMotif.priorite).toBe(0)
    expect(fromMotif).not.toHaveProperty('motif')
  })

  it('préfère typeService si les deux sont fournis', () => {
    const payload = toFileTicketCreateRequest(
      fileTicketCreateSchema.parse({ typeService: 'Passeport', motif: 'ignore' }),
    )
    expect(payload.typeService).toBe('Passeport')
  })
})

describe('parseFileTicketWsEvent', () => {
  const ticketId = '11111111-1111-4111-8111-111111111111'

  it('accepte le payload minimal ticketId/eventType', () => {
    expect(
      parseFileTicketWsEvent(JSON.stringify({ ticketId, eventType: 'APPELE' })),
    ).toEqual({ ticketId, eventType: 'APPELE' })
  })

  it('ignore les champs supplémentaires (ex. nomAffiche) sans les exposer', () => {
    const event = parseFileTicketWsEvent(
      JSON.stringify({
        ticketId,
        eventType: 'CREE',
        nomAffiche: 'Awa Diallo',
        ticket: { nomAffiche: 'secret' },
      }),
    )
    expect(event).toEqual({ ticketId, eventType: 'CREE' })
    expect(event).not.toHaveProperty('nomAffiche')
  })

  it('rejette un JSON invalide ou incomplet', () => {
    expect(parseFileTicketWsEvent('{')).toBeNull()
    expect(parseFileTicketWsEvent(JSON.stringify({ eventType: 'APPELE' }))).toBeNull()
    expect(parseFileTicketWsEvent(JSON.stringify({ ticketId }))).toBeNull()
  })
})

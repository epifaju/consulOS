import { z } from 'zod'

export const FILE_TICKET_STATUTS = [
  'EN_ATTENTE',
  'APPELE',
  'EN_SERVICE',
  'TERMINE',
  'ANNULE',
  'NO_SHOW',
] as const

export type FileTicketStatut = (typeof FILE_TICKET_STATUTS)[number]

/** Niveaux d’affichage dérivés en UI pure (jamais envoyés à l’API). */
export const FILE_PRIORITE_NIVEAUX = ['NORMALE', 'HAUTE', 'URGENTE'] as const

export type FilePrioriteNiveau = (typeof FILE_PRIORITE_NIVEAUX)[number]

export const FILE_PRIORITE_MIN = 0
export const FILE_PRIORITE_MAX = 100
export const FILE_PRIORITE_DEFAULT = 0

/** Seuils UI : ≥80 urgente, ≥50 haute, sinon normale. */
export function prioriteNiveau(priorite: number): FilePrioriteNiveau {
  if (priorite >= 80) return 'URGENTE'
  if (priorite >= 50) return 'HAUTE'
  return 'NORMALE'
}

/** Presets numériques pour les sélecteurs UI (corps API = number). */
export const FILE_PRIORITE_PRESETS = [
  { value: 0, niveau: 'NORMALE' as const },
  { value: 50, niveau: 'HAUTE' as const },
  { value: 80, niveau: 'URGENTE' as const },
] as const

const prioriteSchema = z.number().int().min(FILE_PRIORITE_MIN).max(FILE_PRIORITE_MAX)

export const fileTicketSchema = z.object({
  id: z.string().uuid(),
  numeroJour: z.number().int().positive(),
  dateFile: z.string(),
  statut: z.enum(FILE_TICKET_STATUTS),
  usagerId: z.string().uuid().nullable().optional(),
  rdvId: z.string().uuid().nullable().optional(),
  typeService: z.string(),
  priorite: prioriteSchema,
  guichet: z.string().nullable().optional(),
  agentId: z.string().uuid().nullable().optional(),
  appeleAt: z.string().nullable().optional(),
  termineAt: z.string().nullable().optional(),
  nomAffiche: z.string().nullable().optional(),
  organisationId: z.string().uuid().optional(),
  createdAt: z.string().optional(),
  updatedAt: z.string().optional(),
})

export type FileTicket = z.infer<typeof fileTicketSchema>

/** Payload WS minimal `/topic/file.{orgId}` — pas de PII (ex. nomAffiche). */
export const fileTicketWsEventSchema = z.object({
  ticketId: z.string().uuid(),
  eventType: z.string().min(1),
})

export type FileTicketWsEvent = z.infer<typeof fileTicketWsEventSchema>

export function parseFileTicketWsEvent(body: string): FileTicketWsEvent | null {
  try {
    const parsed: unknown = JSON.parse(body)
    const result = fileTicketWsEventSchema.safeParse(parsed)
    return result.success ? result.data : null
  } catch {
    return null
  }
}

const optionalUuid = z
  .string()
  .optional()
  .transform((value) => {
    const trimmed = value?.trim()
    return trimmed ? trimmed : undefined
  })
  .pipe(z.string().uuid().optional())

const optionalText = (max: number) =>
  z
    .string()
    .max(max)
    .optional()
    .transform((value) => {
      const trimmed = value?.trim()
      return trimmed ? trimmed : undefined
    })

/**
 * Formulaire : `motif` est un alias local optionnel mappé vers `typeService`
 * dans `toFileTicketCreateRequest` (l’API reçoit toujours `typeService`).
 */
export const fileTicketCreateSchema = z.object({
  usagerId: optionalUuid,
  rdvId: optionalUuid,
  typeService: z.string().trim().max(200).optional(),
  motif: z.string().trim().max(200).optional(),
  priorite: prioriteSchema.optional(),
  guichetCible: optionalText(100),
  nomAffiche: optionalText(200),
}).superRefine((data, ctx) => {
  const resolved = (data.typeService?.trim() || data.motif?.trim() || '').trim()
  if (!resolved) {
    ctx.addIssue({
      code: z.ZodIssueCode.custom,
      message: 'Required',
      path: ['typeService'],
    })
  }
})

export type FileTicketCreateFormValues = z.infer<typeof fileTicketCreateSchema>

export interface FileTicketCreateRequest {
  usagerId?: string
  rdvId?: string
  typeService: string
  priorite?: number
  guichetCible?: string
  nomAffiche?: string
}

/** Mappe le formulaire (typeService ou alias motif) vers le body API. */
export function toFileTicketCreateRequest(
  values: FileTicketCreateFormValues,
): FileTicketCreateRequest {
  const typeService = (values.typeService?.trim() || values.motif?.trim() || '').trim()
  return {
    usagerId: values.usagerId,
    rdvId: values.rdvId,
    typeService,
    priorite: values.priorite ?? FILE_PRIORITE_DEFAULT,
    guichetCible: values.guichetCible,
    nomAffiche: values.nomAffiche,
  }
}

export const fileTicketPrioriteUpdateSchema = z.object({
  priorite: prioriteSchema,
})

export type FileTicketPrioriteUpdateRequest = z.infer<typeof fileTicketPrioriteUpdateSchema>

export interface FileAttenteListParams {
  date?: string
  statut?: FileTicketStatut
}

export const fileTicketEventSchema = z.object({
  ticketId: z.string().uuid().optional(),
  organisationId: z.string().uuid().optional(),
  type: z.string().optional(),
})

export type FileTicketEvent = z.infer<typeof fileTicketEventSchema>

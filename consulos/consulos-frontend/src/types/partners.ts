import { z } from 'zod'

export const partnerCodeSchema = z.enum(['OFPRA', 'DGFIP'])
export type PartnerCode = z.infer<typeof partnerCodeSchema>

export const partnerExchangeStatusSchema = z.enum([
  'PENDING',
  'FOUND',
  'NOT_FOUND',
  'UNKNOWN',
  'ERROR',
  'TIMEOUT',
])
export type PartnerExchangeStatus = z.infer<typeof partnerExchangeStatusSchema>

export const partnerFlagSchema = z.object({
  enabled: z.boolean(),
})
export type PartnerFlag = z.infer<typeof partnerFlagSchema>

/** Aligné sur PartnersStatusDTO : ofpra/dgfip = PartnerFlagDTO { enabled }. */
export const partnersStatusSchema = z.object({
  enabled: z.boolean(),
  provider: z.string(),
  ofpra: partnerFlagSchema,
  dgfip: partnerFlagSchema,
})
export type PartnersStatus = z.infer<typeof partnersStatusSchema>

export const partnerExchangeSchema = z.object({
  id: z.string().uuid(),
  organisationId: z.string().uuid().nullable().optional(),
  dossierId: z.string().uuid(),
  partner: partnerCodeSchema,
  direction: z.string().optional(),
  requestFingerprint: z.string().nullable().optional(),
  status: partnerExchangeStatusSchema,
  resultCode: z.string().nullable().optional(),
  resultLabel: z.string().nullable().optional(),
  rawStubCode: z.string().nullable().optional(),
  createdAt: z.string(),
  createdBy: z.string().nullable().optional(),
})
export type PartnerExchange = z.infer<typeof partnerExchangeSchema>

export const partnerExchangeSummarySchema = z.object({
  id: z.string().uuid(),
  dossierId: z.string().uuid(),
  partner: partnerCodeSchema,
  status: partnerExchangeStatusSchema,
  resultCode: z.string().nullable().optional(),
  resultLabel: z.string().nullable().optional(),
  createdAt: z.string(),
})
export type PartnerExchangeSummary = z.infer<typeof partnerExchangeSummarySchema>

export const ofpraConsultationSchema = z.object({
  dossierId: z.string().uuid(),
  usagerId: z.string().uuid(),
  referenceExterne: z.string().max(120).optional(),
})
export type OfpraConsultationRequest = z.infer<typeof ofpraConsultationSchema>

export const dgfipConsultationSchema = z.object({
  dossierId: z.string().uuid(),
  usagerId: z.string().uuid(),
  identifiantFiscal: z.string().max(120).optional(),
  periode: z.string().max(40).optional(),
})
export type DgfipConsultationRequest = z.infer<typeof dgfipConsultationSchema>

export interface PartnerExchangesPage {
  content: PartnerExchangeSummary[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

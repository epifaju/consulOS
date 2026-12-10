import { z } from 'zod'

export const aiAssistKindSchema = z.enum(['SUMMARY', 'COMMENT_SUGGESTION', 'DRAFT_HELP'])
export type AiAssistKind = z.infer<typeof aiAssistKindSchema>

export const aiLocaleSchema = z.enum(['fr', 'en', 'pt'])
export type AiLocale = z.infer<typeof aiLocaleSchema>

export const aiStatusSchema = z.object({
  enabled: z.boolean(),
  provider: z.string(),
  allowExternal: z.boolean(),
  capabilities: z.array(z.string()).optional(),
})
export type AiStatus = z.infer<typeof aiStatusSchema>

export const aiAssistSchema = z.object({
  requestId: z.string(),
  dossierId: z.string().uuid(),
  kind: aiAssistKindSchema,
  text: z.string(),
  provider: z.string(),
  model: z.string().nullable().optional(),
  createdAt: z.string(),
  disclaimer: z.string().nullable().optional(),
  usage: z
    .object({
      promptTokens: z.number().optional(),
    })
    .nullable()
    .optional(),
})
export type AiAssist = z.infer<typeof aiAssistSchema>

export const aiSummaryRequestSchema = z.object({
  locale: aiLocaleSchema.optional(),
})
export type AiSummaryRequest = z.infer<typeof aiSummaryRequestSchema>

export const aiCommentSuggestionRequestSchema = z.object({
  intent: z.string().max(500).optional(),
  locale: aiLocaleSchema.optional(),
})
export type AiCommentSuggestionRequest = z.infer<typeof aiCommentSuggestionRequestSchema>

export const aiDraftHelpRequestSchema = z.object({
  draft: z.string().min(1).max(8000),
  instruction: z.string().max(1000).optional(),
  locale: aiLocaleSchema.optional(),
})
export type AiDraftHelpRequest = z.infer<typeof aiDraftHelpRequestSchema>

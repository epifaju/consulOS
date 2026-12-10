import { useMutation, useQuery } from '@tanstack/react-query'
import { isFeatureUnavailable } from '@/lib/featureAvailability'
import { aiAssistService } from '@/services/aiAssistService'
import {
  aiAssistSchema,
  aiCommentSuggestionRequestSchema,
  aiDraftHelpRequestSchema,
  aiStatusSchema,
  aiSummaryRequestSchema,
  type AiAssist,
  type AiCommentSuggestionRequest,
  type AiDraftHelpRequest,
  type AiStatus,
  type AiSummaryRequest,
} from '@/types/ai'

export function useAiStatus(enabled = true) {
  return useQuery({
    queryKey: ['ai', 'status'],
    queryFn: async (): Promise<AiStatus | null> => {
      try {
        const response = await aiAssistService.getStatus()
        return aiStatusSchema.parse(response.data.data)
      } catch (error) {
        if (isFeatureUnavailable(error)) {
          return null
        }
        throw error
      }
    },
    enabled,
    retry: false,
  })
}

export function useAiSummary(dossierId: string) {
  return useMutation({
    mutationFn: async (body: AiSummaryRequest = {}): Promise<AiAssist> => {
      const parsed = aiSummaryRequestSchema.parse(body)
      const response = await aiAssistService.summarize(dossierId, parsed)
      return aiAssistSchema.parse(response.data.data)
    },
  })
}

export function useAiCommentSuggestion(dossierId: string) {
  return useMutation({
    mutationFn: async (body: AiCommentSuggestionRequest = {}): Promise<AiAssist> => {
      const parsed = aiCommentSuggestionRequestSchema.parse(body)
      const response = await aiAssistService.suggestComment(dossierId, parsed)
      return aiAssistSchema.parse(response.data.data)
    },
  })
}

export function useAiDraftHelp(dossierId: string) {
  return useMutation({
    mutationFn: async (body: AiDraftHelpRequest): Promise<AiAssist> => {
      const parsed = aiDraftHelpRequestSchema.parse(body)
      const response = await aiAssistService.draftHelp(dossierId, parsed)
      return aiAssistSchema.parse(response.data.data)
    },
  })
}

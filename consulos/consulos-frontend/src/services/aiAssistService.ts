import { apiClient } from '@/lib/apiClient'
import type { ApiResponse } from '@/types/api'
import type {
  AiAssist,
  AiCommentSuggestionRequest,
  AiDraftHelpRequest,
  AiStatus,
  AiSummaryRequest,
} from '@/types/ai'

export const aiAssistService = {
  getStatus: () => apiClient.get<ApiResponse<AiStatus>>('/ai/status'),

  summarize: (dossierId: string, body: AiSummaryRequest = {}) =>
    apiClient.post<ApiResponse<AiAssist>>(`/ai/dossiers/${dossierId}/summary`, body),

  suggestComment: (dossierId: string, body: AiCommentSuggestionRequest = {}) =>
    apiClient.post<ApiResponse<AiAssist>>(
      `/ai/dossiers/${dossierId}/comment-suggestion`,
      body,
    ),

  draftHelp: (dossierId: string, body: AiDraftHelpRequest) =>
    apiClient.post<ApiResponse<AiAssist>>(`/ai/dossiers/${dossierId}/draft-help`, body),
}

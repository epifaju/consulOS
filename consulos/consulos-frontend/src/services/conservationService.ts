import { apiClient } from '@/lib/apiClient'
import type { ApiResponse } from '@/types/api'
import type { PageResponse } from '@/types/document'
import type {
  ConservationEcheance,
  ConservationPolitique,
  ConservationPolitiqueUpdateRequest,
} from '@/types/conservation'

export const conservationService = {
  list: () =>
    apiClient.get<ApiResponse<ConservationPolitique[]>>(
      '/organisations/me/conservation-documentaire',
    ),

  update: (typeDocument: string, dto: ConservationPolitiqueUpdateRequest) =>
    apiClient.put<ApiResponse<ConservationPolitique>>(
      `/organisations/me/conservation-documentaire/${encodeURIComponent(typeDocument)}`,
      dto,
    ),

  listEcheances: () =>
    apiClient.get<ApiResponse<PageResponse<ConservationEcheance>>>(
      '/organisations/me/conservation-documentaire/echeances',
    ),
}

import { apiClient } from '@/lib/apiClient'
import type { ApiResponse } from '@/types/api'
import type { Consentement, ConsentementCreateRequest } from '@/types/consentement'

export const consentementService = {
  list: (usagerId: string) =>
    apiClient.get<ApiResponse<Consentement[]>>(`/usagers/${usagerId}/consentements`),

  create: (usagerId: string, dto: ConsentementCreateRequest) =>
    apiClient.post<ApiResponse<Consentement>>(`/usagers/${usagerId}/consentements`, dto),
}

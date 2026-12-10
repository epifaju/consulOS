import { apiClient } from '@/lib/apiClient'
import type { ApiResponse } from '@/types/api'
import type {
  DgfipConsultationRequest,
  OfpraConsultationRequest,
  PartnerExchange,
  PartnerExchangesPage,
  PartnersStatus,
} from '@/types/partners'

export const partnerService = {
  getStatus: () => apiClient.get<ApiResponse<PartnersStatus>>('/partners/status'),

  consultOfpra: (body: OfpraConsultationRequest) =>
    apiClient.post<ApiResponse<PartnerExchange>>('/partners/ofpra/consultations', body),

  consultDgfip: (body: DgfipConsultationRequest) =>
    apiClient.post<ApiResponse<PartnerExchange>>('/partners/dgfip/consultations', body),

  getExchange: (exchangeId: string) =>
    apiClient.get<ApiResponse<PartnerExchange>>(`/partners/exchanges/${exchangeId}`),

  listDossierExchanges: (dossierId: string, page = 0, size = 20) =>
    apiClient.get<ApiResponse<PartnerExchangesPage>>(
      `/dossiers/${dossierId}/partner-exchanges`,
      { params: { page, size } },
    ),
}

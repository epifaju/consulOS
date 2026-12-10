import { apiClient } from '@/lib/apiClient'
import type { ApiResponse } from '@/types/api'
import type {
  DoublonGroup,
  DoublonParams,
  PageResponse,
  UsagerActivityItem,
  UsagerAnonymisation,
  UsagerAnonymiserRequest,
  UsagerCreateRequest,
  UsagerCreateResponse,
  UsagerDetail,
  UsagerDocumentSummary,
  UsagerLinkedDossier,
  UsagerListParams,
  UsagerSummary,
  UsagerUpdateRequest,
} from '@/types/usager'

export const usagerService = {
  list: (params: UsagerListParams) =>
    apiClient.get<ApiResponse<PageResponse<UsagerSummary>>>('/usagers', { params }),

  getById: (id: string) =>
    apiClient.get<ApiResponse<UsagerDetail>>(`/usagers/${id}`),

  create: (dto: UsagerCreateRequest) =>
    apiClient.post<ApiResponse<UsagerCreateResponse>>('/usagers', dto),

  update: (id: string, dto: UsagerUpdateRequest) =>
    apiClient.put<ApiResponse<UsagerDetail>>(`/usagers/${id}`, dto),

  delete: (id: string) => apiClient.delete(`/usagers/${id}`),

  anonymiser: (id: string, dto: UsagerAnonymiserRequest) =>
    apiClient.post<ApiResponse<UsagerAnonymisation>>(`/usagers/${id}/anonymiser`, dto),

  getAnonymisation: (id: string) =>
    apiClient.get<ApiResponse<UsagerAnonymisation>>(`/usagers/${id}/anonymisation`),

  search: (q: string) =>
    apiClient.get<ApiResponse<UsagerSummary[]>>('/usagers/search', { params: { q } }),

  /** POST body JSON — ne pas passer numeroDocument en query string. */
  doublons: (params: DoublonParams) =>
    apiClient.post<ApiResponse<DoublonGroup[]>>('/usagers/doublons/search', {
      nom: params.nom,
      prenom: params.prenom,
      dateNaissance: params.dateNaissance,
      nationalite: params.nationalite,
      numeroDocument: params.numeroDocument,
      excludeId: params.excludeId,
    }),

  exportRgpd: (id: string) =>
    apiClient.get<Blob>(`/usagers/${id}/export-rgpd`, { responseType: 'blob' }),

  exportFichePdf: (id: string) =>
    apiClient.get<Blob>(`/usagers/${id}/fiche/pdf`, { responseType: 'blob' }),

  listDossiers: (id: string) =>
    apiClient.get<ApiResponse<UsagerLinkedDossier[]>>(`/usager-queries/${id}/dossiers`),

  listActivity: (id: string) =>
    apiClient.get<ApiResponse<UsagerActivityItem[]>>(`/usager-queries/${id}/activity`),

  listDocuments: (id: string) =>
    apiClient.get<ApiResponse<UsagerDocumentSummary[]>>(`/usager-queries/${id}/documents`),
}

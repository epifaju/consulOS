import { apiClient } from '@/lib/apiClient'
import type { ApiResponse } from '@/types/api'
import type {
  FileAttenteListParams,
  FileTicket,
  FileTicketCreateRequest,
  FileTicketPrioriteUpdateRequest,
} from '@/types/fileAttente'

export const fileAttenteService = {
  list: (params?: FileAttenteListParams) =>
    apiClient.get<ApiResponse<FileTicket[]>>('/file-attente', { params }),

  create: (dto: FileTicketCreateRequest) =>
    apiClient.post<ApiResponse<FileTicket>>('/file-attente/tickets', dto),

  appeler: (id: string) =>
    apiClient.post<ApiResponse<FileTicket>>(`/file-attente/tickets/${id}/appeler`),

  prendre: (id: string) =>
    apiClient.post<ApiResponse<FileTicket>>(`/file-attente/tickets/${id}/prendre`),

  terminer: (id: string) =>
    apiClient.post<ApiResponse<FileTicket>>(`/file-attente/tickets/${id}/terminer`),

  /** POST sans body — le backend n’accepte pas de motif d’annulation. */
  annuler: (id: string) =>
    apiClient.post<ApiResponse<FileTicket>>(`/file-attente/tickets/${id}/annuler`),

  noShow: (id: string) =>
    apiClient.post<ApiResponse<FileTicket>>(`/file-attente/tickets/${id}/no-show`),

  updatePriorite: (id: string, dto: FileTicketPrioriteUpdateRequest) =>
    apiClient.patch<ApiResponse<FileTicket>>(`/file-attente/tickets/${id}/priorite`, dto),
}

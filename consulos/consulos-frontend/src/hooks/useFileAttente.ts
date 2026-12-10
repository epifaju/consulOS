import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { fileAttenteService } from '@/services/fileAttenteService'
import type {
  FileAttenteListParams,
  FileTicketCreateRequest,
  FileTicketPrioriteUpdateRequest,
} from '@/types/fileAttente'

export const fileAttenteKeys = {
  all: ['file-attente'] as const,
  list: (params?: FileAttenteListParams) => [...fileAttenteKeys.all, 'list', params] as const,
}

export function useFileAttente(params?: FileAttenteListParams) {
  return useQuery({
    queryKey: fileAttenteKeys.list(params),
    queryFn: async () => {
      const response = await fileAttenteService.list(params)
      return response.data.data
    },
  })
}

function invalidateFileAttente(queryClient: ReturnType<typeof useQueryClient>) {
  void queryClient.invalidateQueries({ queryKey: fileAttenteKeys.all })
}

export function useCreateFileTicket() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dto: FileTicketCreateRequest) => fileAttenteService.create(dto),
    onSuccess: () => invalidateFileAttente(queryClient),
  })
}

export function useAppelerFileTicket() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => fileAttenteService.appeler(id),
    onSuccess: () => invalidateFileAttente(queryClient),
  })
}

export function usePrendreFileTicket() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => fileAttenteService.prendre(id),
    onSuccess: () => invalidateFileAttente(queryClient),
  })
}

export function useTerminerFileTicket() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => fileAttenteService.terminer(id),
    onSuccess: () => invalidateFileAttente(queryClient),
  })
}

export function useAnnulerFileTicket() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => fileAttenteService.annuler(id),
    onSuccess: () => invalidateFileAttente(queryClient),
  })
}

export function useNoShowFileTicket() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => fileAttenteService.noShow(id),
    onSuccess: () => invalidateFileAttente(queryClient),
  })
}

export function useUpdateFileTicketPriorite() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, dto }: { id: string; dto: FileTicketPrioriteUpdateRequest }) =>
      fileAttenteService.updatePriorite(id, dto),
    onSuccess: () => invalidateFileAttente(queryClient),
  })
}

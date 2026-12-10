import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { conservationService } from '@/services/conservationService'
import type { ConservationPolitiqueUpdateRequest } from '@/types/conservation'

export function useConservationPolitiques(enabled = true) {
  return useQuery({
    queryKey: ['conservation-documentaire'],
    queryFn: async () => {
      const response = await conservationService.list()
      return response.data.data
    },
    enabled,
  })
}

export function useConservationEcheances(enabled = true) {
  return useQuery({
    queryKey: ['conservation-documentaire-echeances'],
    queryFn: async () => {
      const response = await conservationService.listEcheances()
      return response.data.data
    },
    enabled,
  })
}

export function useUpdateConservationPolitique() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({
      typeDocument,
      dto,
    }: {
      typeDocument: string
      dto: ConservationPolitiqueUpdateRequest
    }) => conservationService.update(typeDocument, dto),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['conservation-documentaire'] })
      void queryClient.invalidateQueries({ queryKey: ['conservation-documentaire-echeances'] })
    },
  })
}

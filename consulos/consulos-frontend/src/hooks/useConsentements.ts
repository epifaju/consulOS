import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { consentementService } from '@/services/consentementService'
import type { ConsentementCreateRequest } from '@/types/consentement'

export function useUsagerConsentements(usagerId: string, enabled = true) {
  return useQuery({
    queryKey: ['usager-consentements', usagerId],
    queryFn: async () => {
      const response = await consentementService.list(usagerId)
      return response.data.data
    },
    enabled: Boolean(usagerId) && enabled,
  })
}

export function useCreateUsagerConsentement(usagerId: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dto: ConsentementCreateRequest) => consentementService.create(usagerId, dto),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['usager-consentements', usagerId] })
    },
  })
}

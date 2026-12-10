import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { auditRetentionService } from '@/services/auditRetentionService'
import type {
  AuditRetentionPurgeRequest,
  AuditRetentionUpdateRequest,
} from '@/types/auditRetention'

export function useAuditRetention(enabled = true) {
  return useQuery({
    queryKey: ['audit-retention'],
    queryFn: async () => {
      const response = await auditRetentionService.get()
      return response.data.data
    },
    enabled,
  })
}

export function useAuditRetentionRuns(enabled = true) {
  return useQuery({
    queryKey: ['audit-retention-runs'],
    queryFn: async () => {
      const response = await auditRetentionService.listRuns()
      return response.data.data
    },
    enabled,
  })
}

export function useUpdateAuditRetention() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dto: AuditRetentionUpdateRequest) => auditRetentionService.update(dto),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['audit-retention'] })
    },
  })
}

export function usePurgeAuditRetention() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (dto: AuditRetentionPurgeRequest = {}) => auditRetentionService.purge(dto),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['audit-retention-runs'] })
    },
  })
}

import { apiClient } from '@/lib/apiClient'
import type { ApiResponse } from '@/types/api'
import type { PageResponse } from '@/types/audit'
import type {
  AuditRetentionConfig,
  AuditRetentionPurgeRequest,
  AuditRetentionPurgeResult,
  AuditRetentionRun,
  AuditRetentionUpdateRequest,
} from '@/types/auditRetention'

export const auditRetentionService = {
  get: () =>
    apiClient.get<ApiResponse<AuditRetentionConfig>>('/organisations/me/audit-retention'),

  update: (dto: AuditRetentionUpdateRequest) =>
    apiClient.put<ApiResponse<AuditRetentionConfig>>('/organisations/me/audit-retention', dto),

  purge: (dto: AuditRetentionPurgeRequest = {}) =>
    apiClient.post<ApiResponse<AuditRetentionPurgeResult>>(
      '/organisations/me/audit-retention/purge',
      dto,
    ),

  listRuns: () =>
    apiClient.get<ApiResponse<PageResponse<AuditRetentionRun>>>(
      '/organisations/me/audit-retention/runs',
    ),
}

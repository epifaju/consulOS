export interface AuditRetentionConfig {
  retentionYears: number
  updatedAt?: string | null
}

export interface AuditRetentionUpdateRequest {
  retentionYears: number
}

export interface AuditRetentionPurgeRequest {
  dryRun?: boolean
}

export interface AuditRetentionPurgeResult {
  candidatesCount: number
  deletedCount: number
  runId: string
}

export type AuditRetentionTrigger = 'JOB' | 'ADMIN'

export interface AuditRetentionRun {
  id: string
  organisationId?: string
  startedAt: string
  finishedAt: string | null
  dryRun: boolean
  candidatesCount: number
  deletedCount: number
  triggeredBy: AuditRetentionTrigger
  triggeredByUserId: string | null
}

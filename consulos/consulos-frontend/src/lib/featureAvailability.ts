import axios from 'axios'
import type { ApiResponse } from '@/types/api'

const DISABLED_CODES = new Set([
  'PARTNER_DISABLED',
  'AI_DISABLED',
  'FEATURE_DISABLED',
])

export function getApiErrorCode(error: unknown): string | null {
  if (!axios.isAxiosError(error)) {
    return null
  }
  const data = error.response?.data as ApiResponse<unknown> | undefined
  return data?.errorCode ?? null
}

/** Flags OFF / bean absent → 404 ou code métier disabled. */
export function isFeatureUnavailable(error: unknown): boolean {
  if (!axios.isAxiosError(error)) {
    return false
  }
  const status = error.response?.status
  const code = getApiErrorCode(error)
  return status === 404 || (code != null && DISABLED_CODES.has(code))
}

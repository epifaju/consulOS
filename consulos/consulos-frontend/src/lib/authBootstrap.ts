import { apiClient } from '@/lib/apiClient'
import { refreshAccessToken } from '@/lib/refreshSession'
import { useAuthStore } from '@/stores/authStore'
import type { ApiResponse } from '@/types/api'
import type { UserProfile } from '@/types/user'

let inFlight: Promise<boolean> | null = null

/** Restaure la session depuis le cookie refresh (rechargement de page). */
export function bootstrapAuthSession(): Promise<boolean> {
  if (!inFlight) {
    inFlight = restoreSession().finally(() => {
      inFlight = null
    })
  }
  return inFlight
}

async function restoreSession(): Promise<boolean> {
  try {
    const accessToken = await refreshAccessToken()
    if (!accessToken) {
      return false
    }

    useAuthStore.getState().updateToken(accessToken)

    const meResponse = await apiClient.get<ApiResponse<UserProfile>>('/auth/me')
    const user = meResponse.data.data
    if (!user) {
      useAuthStore.getState().logout()
      return false
    }

    useAuthStore.getState().login(accessToken, user)
    return true
  } catch {
    useAuthStore.getState().logout()
    return false
  }
}

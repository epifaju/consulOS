import axios from 'axios'
import { useAuthStore } from '@/stores/authStore'

let inFlight: Promise<string | null> | null = null

/** Un seul POST /auth/refresh à la fois, partagé par le bootstrap et l'intercepteur. */
export function refreshAccessToken(): Promise<string | null> {
  if (!inFlight) {
    inFlight = requestRefresh().finally(() => {
      inFlight = null
    })
  }
  return inFlight
}

async function requestRefresh(): Promise<string | null> {
  const response = await axios.post('/api/v1/auth/refresh', {}, { withCredentials: true })
  const accessToken = response.data?.data?.accessToken as string | undefined
  if (!accessToken) {
    return null
  }
  useAuthStore.getState().updateToken(accessToken)
  return accessToken
}

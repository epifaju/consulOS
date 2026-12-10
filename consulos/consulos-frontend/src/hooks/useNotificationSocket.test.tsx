import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { renderHook } from '@testing-library/react'
import { type ReactNode } from 'react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useNotificationSocket } from '@/hooks/useNotificationSocket'
import { useAuthStore } from '@/stores/authStore'
import type { UserProfile } from '@/types/user'

const { subscribe, activate, deactivate, ClientMock } = vi.hoisted(() => {
  const subscribe = vi.fn()
  const activate = vi.fn()
  const deactivate = vi.fn().mockResolvedValue(undefined)
  const ClientMock = vi.fn()
  return { subscribe, activate, deactivate, ClientMock }
})

vi.mock('@stomp/stompjs', () => ({
  Client: ClientMock,
}))

vi.mock('sockjs-client', () => ({
  default: vi.fn(),
}))

vi.mock('@/hooks/use-toast', () => ({
  toast: vi.fn(),
}))

const orgId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'

function profile(role: string): UserProfile {
  return {
    id: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
    email: 'user@example.com',
    nom: 'Test',
    prenom: 'User',
    role,
    organisationId: orgId,
  }
}

describe('useNotificationSocket', () => {
  let queryClient: QueryClient

  beforeEach(() => {
    subscribe.mockReset()
    activate.mockReset()
    deactivate.mockReset()
    ClientMock.mockReset()
    ClientMock.mockImplementation(function ClientImpl(this: {
      subscribe: typeof subscribe
      activate: () => void
      deactivate: typeof deactivate
    }, config: { onConnect?: () => void }) {
      this.subscribe = subscribe
      this.activate = () => {
        activate()
        config.onConnect?.()
      }
      this.deactivate = deactivate
    })
    useAuthStore.setState({
      accessToken: null,
      user: null,
      isAuthenticated: false,
    })
    queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })
  })

  function wrapper({ children }: { children: ReactNode }) {
    return <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
  }

  it('s’abonne au topic file pour ACCUEIL (file:read)', () => {
    useAuthStore.setState({
      accessToken: 'token',
      user: profile('ROLE_ACCUEIL'),
      isAuthenticated: true,
    })

    renderHook(() => useNotificationSocket(true), { wrapper })

    expect(activate).toHaveBeenCalled()
    expect(subscribe).toHaveBeenCalledWith(
      '/user/queue/notifications',
      expect.any(Function),
    )
    expect(subscribe).toHaveBeenCalledWith(
      `/topic/file.${orgId}`,
      expect.any(Function),
    )
  })

  it('ne s’abonne pas au topic file pour CAISSIER', () => {
    useAuthStore.setState({
      accessToken: 'token',
      user: profile('ROLE_CAISSIER'),
      isAuthenticated: true,
    })

    renderHook(() => useNotificationSocket(true), { wrapper })

    expect(subscribe).toHaveBeenCalledWith(
      '/user/queue/notifications',
      expect.any(Function),
    )
    const destinations = subscribe.mock.calls.map((call) => call[0] as string)
    expect(destinations.some((d) => d.startsWith('/topic/file.'))).toBe(false)
  })

  it('invalide la query file sur event WS minimal sans lire nomAffiche', () => {
    useAuthStore.setState({
      accessToken: 'token',
      user: profile('ROLE_AGENT'),
      isAuthenticated: true,
    })
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries')

    renderHook(() => useNotificationSocket(true), { wrapper })

    const fileHandler = subscribe.mock.calls.find(
      (call) => call[0] === `/topic/file.${orgId}`,
    )?.[1] as ((frame: { body: string }) => void) | undefined

    expect(fileHandler).toBeTypeOf('function')
    fileHandler?.({
      body: JSON.stringify({
        ticketId: '11111111-1111-4111-8111-111111111111',
        eventType: 'APPELE',
        nomAffiche: 'ne-pas-utiliser',
      }),
    })

    expect(invalidateSpy).toHaveBeenCalledWith({
      queryKey: ['file-attente'],
    })
  })
})

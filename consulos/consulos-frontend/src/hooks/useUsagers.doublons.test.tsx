import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { renderHook, waitFor } from '@testing-library/react'
import { type ReactNode } from 'react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useDoublons } from '@/hooks/useUsagers'
import type { DoublonGroup } from '@/types/usager'

const { doublons } = vi.hoisted(() => ({
  doublons: vi.fn(),
}))

vi.mock('@/services/usagerService', () => ({
  usagerService: {
    doublons: (...args: unknown[]) => doublons(...args),
  },
}))

const groups: DoublonGroup[] = [
  {
    motif: 'NUMERO_DOCUMENT',
    similaires: [
      {
        id: 'cccccccc-cccc-4ccc-8ccc-cccccccccccc',
        numero: 'U-1',
        nom: 'Diallo',
        prenom: 'Awa',
        nationalite: 'GNB',
        typeUsager: 'DIASPORA',
        telephone: null,
        email: null,
        actif: true,
      },
    ],
  },
]

describe('useDoublons', () => {
  let queryClient: QueryClient

  beforeEach(() => {
    doublons.mockReset()
    doublons.mockResolvedValue({ data: { data: groups } })
    queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })
  })

  function wrapper({ children }: { children: ReactNode }) {
    return <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
  }

  it('appelle le service avec le body JSON (POST search)', async () => {
    const params = {
      nom: 'Diallo',
      prenom: 'Awa',
      dateNaissance: '1990-01-01',
      nationalite: 'GNB',
      numeroDocument: 'P123456',
      excludeId: undefined,
    }

    const { result } = renderHook(() => useDoublons(params), { wrapper })

    await waitFor(() => {
      expect(result.current.isSuccess).toBe(true)
    })
    expect(doublons).toHaveBeenCalledWith(params)
    expect(result.current.data).toEqual(groups)
  })

  it('ne fetch pas sans critères (nom+date+nat ou numeroDocument)', () => {
    const { result } = renderHook(
      () => useDoublons({ nom: 'X', dateNaissance: '', nationalite: '' }),
      { wrapper },
    )

    expect(result.current.fetchStatus).toBe('idle')
    expect(doublons).not.toHaveBeenCalled()
  })
})

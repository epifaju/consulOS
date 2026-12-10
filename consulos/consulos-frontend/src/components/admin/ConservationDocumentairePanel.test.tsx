import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ConservationDocumentairePanel } from '@/components/admin/ConservationDocumentairePanel'
import type { ConservationEcheance, ConservationPolitique } from '@/types/conservation'
import type { PageResponse } from '@/types/document'

function emptyEcheancesPage(
  content: ConservationEcheance[] = [],
): PageResponse<ConservationEcheance> {
  return {
    content,
    page: 0,
    size: 20,
    totalElements: content.length,
    totalPages: content.length > 0 ? 1 : 0,
    first: true,
    last: true,
  }
}

const { authState, politiquesState, echeancesState, updateMutate } = vi.hoisted(() => ({
  authState: { user: { role: 'ROLE_ADMIN' } as { role: string } | null },
  politiquesState: {
    data: [] as ConservationPolitique[],
    isLoading: false,
  },
  echeancesState: {
    data: {
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
      first: true,
      last: true,
    } as PageResponse<ConservationEcheance>,
    isLoading: false,
  },
  updateMutate: vi.fn(),
}))

vi.mock('@/stores/authStore', () => ({
  useAuthStore: (selector: (state: typeof authState) => unknown) => selector(authState),
}))

vi.mock('@/hooks/useConservation', () => ({
  useConservationPolitiques: () => politiquesState,
  useConservationEcheances: () => echeancesState,
  useUpdateConservationPolitique: () => ({
    mutate: updateMutate,
    isPending: false,
  }),
}))

vi.mock('@/hooks/use-toast', () => ({
  toast: vi.fn(),
}))

function renderPanel() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={queryClient}>
      <ConservationDocumentairePanel />
    </QueryClientProvider>,
  )
}

describe('ConservationDocumentairePanel', () => {
  beforeEach(() => {
    authState.user = { role: 'ROLE_ADMIN' }
    politiquesState.data = [
      { typeDocument: 'PASSEPORT', dureeMois: 120, actif: true },
    ]
    politiquesState.isLoading = false
    echeancesState.data = emptyEcheancesPage([
      {
        documentId: 'd1',
        typeDocument: 'PASSEPORT',
        usagerId: 'u1',
        dossierId: null,
        nomOriginal: 'passeport.pdf',
        createdAt: '2020-01-01T00:00:00Z',
        echeanceAt: '2030-01-01T00:00:00Z',
        dureeMoisAppliquee: 120,
        politiqueActive: true,
      },
    ])
    echeancesState.isLoading = false
    updateMutate.mockReset()
  })

  it('rend les politiques et échéances pour ADMIN', async () => {
    renderPanel()
    expect(screen.getByText(/aucune purge automatique/i)).toBeInTheDocument()
    expect(await screen.findByText('Passeport')).toBeInTheDocument()
    expect(screen.getByText('PASSEPORT')).toBeInTheDocument()
    await waitFor(() => {
      expect(screen.getByDisplayValue('120')).toBeInTheDocument()
    })
    expect(screen.getByText(/passeport\.pdf/i)).toBeInTheDocument()
  })

  it('enregistre une durée pour un type de document', async () => {
    const user = userEvent.setup()
    renderPanel()
    await waitFor(() => {
      expect(screen.getByDisplayValue('120')).toBeInTheDocument()
    })
    const saveButtons = screen.getAllByRole('button', { name: /Enregistrer/i })
    await user.click(saveButtons[0]!)
    expect(updateMutate).toHaveBeenCalledWith(
      expect.objectContaining({
        typeDocument: 'PASSEPORT',
        dto: { dureeMois: 120, actif: true },
      }),
      expect.any(Object),
    )
  })

  it('bloque l’UI hors rôle ADMIN', () => {
    authState.user = { role: 'ROLE_AGENT' }
    renderPanel()
    expect(screen.getByText(/Réservé aux administrateurs/i)).toBeInTheDocument()
    expect(screen.queryByText(/Durées de conservation/i)).toBeNull()
  })
})

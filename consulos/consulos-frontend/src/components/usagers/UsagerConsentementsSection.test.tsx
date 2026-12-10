import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { UsagerConsentementsSection } from '@/components/usagers/UsagerConsentementsSection'
import type { Consentement } from '@/types/consentement'

const mockConsentements: Consentement[] = [
  {
    id: 'c1',
    usagerId: 'u1',
    typeConsentement: 'TRAITEMENT_DONNEES_PERSONNELLES',
    decision: 'ACCORD',
    consentementAt: '2024-05-01T10:00:00Z',
    canal: 'GUICHET',
    commentaire: 'Signé au guichet',
    createdAt: '2024-05-01T10:00:00Z',
    enregistreParUserId: 'agent-1',
  },
]

const { authState, listState, createMutate } = vi.hoisted(() => ({
  authState: { user: { role: 'ROLE_AGENT' } as { role: string } | null },
  listState: {
    data: [] as Consentement[],
    isLoading: false,
  },
  createMutate: vi.fn(),
}))

vi.mock('@/stores/authStore', () => ({
  useAuthStore: (selector: (state: typeof authState) => unknown) => selector(authState),
}))

vi.mock('@/hooks/useConsentements', () => ({
  useUsagerConsentements: () => listState,
  useCreateUsagerConsentement: () => ({
    mutate: createMutate,
    isPending: false,
  }),
}))

vi.mock('@/hooks/use-toast', () => ({
  toast: vi.fn(),
}))

function renderSection(props?: { readOnly?: boolean }) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={queryClient}>
      <UsagerConsentementsSection usagerId="u1" readOnly={props?.readOnly} />
    </QueryClientProvider>,
  )
}

describe('UsagerConsentementsSection', () => {
  beforeEach(() => {
    authState.user = { role: 'ROLE_AGENT' }
    listState.data = mockConsentements
    listState.isLoading = false
    createMutate.mockReset()
  })

  it('affiche l’historique des consentements', () => {
    renderSection()
    expect(screen.getByText(/Historique des consentements/i)).toBeInTheDocument()
    expect(screen.getAllByText(/Traitement des données personnelles/i).length).toBeGreaterThan(0)
    expect(screen.getByText(/Signé au guichet/i)).toBeInTheDocument()
    expect(screen.getAllByText('Accord').length).toBeGreaterThan(0)
  })

  it('soumet un nouveau consentement', async () => {
    const user = userEvent.setup()
    listState.data = []
    renderSection()

    expect(screen.getByText(/Enregistrer un consentement/i)).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /^Enregistrer$/i }))

    await waitFor(() => {
      expect(createMutate).toHaveBeenCalledWith(
        expect.objectContaining({
          typeConsentement: 'TRAITEMENT_DONNEES_PERSONNELLES',
          decision: 'ACCORD',
        }),
        expect.any(Object),
      )
    })
  })

  it('masque le formulaire en lecture seule (usager anonymisé)', () => {
    renderSection({ readOnly: true })
    expect(screen.getByText(/consultation seule/i)).toBeInTheDocument()
    expect(screen.queryByText(/Enregistrer un consentement/i)).toBeNull()
  })

  it('masque la section pour un rôle non autorisé', () => {
    authState.user = { role: 'ROLE_CAISSIER' }
    const { container } = renderSection()
    expect(container).toBeEmptyDOMElement()
  })
})

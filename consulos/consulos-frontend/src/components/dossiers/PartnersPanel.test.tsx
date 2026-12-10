import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { PartnersPanel } from '@/components/dossiers/PartnersPanel'
import type { PartnerExchangeSummary, PartnersStatus } from '@/types/partners'

const {
  authState,
  statusState,
  exchangesState,
  ofpraMutate,
  dgfipMutate,
} = vi.hoisted(() => ({
  authState: { user: { role: 'ROLE_AGENT' } as { role: string } | null },
  statusState: {
    data: null as PartnersStatus | null,
    isLoading: false,
    isSuccess: true,
    error: null as Error | null,
  },
  exchangesState: {
    data: {
      page: {
        content: [] as PartnerExchangeSummary[],
        page: 0,
        size: 20,
        totalElements: 0,
        totalPages: 0,
      },
      unavailable: false,
    },
    isLoading: false,
    error: null as Error | null,
  },
  ofpraMutate: vi.fn(),
  dgfipMutate: vi.fn(),
}))

vi.mock('@/stores/authStore', () => ({
  useAuthStore: (selector: (state: typeof authState) => unknown) => selector(authState),
}))

vi.mock('@/hooks/usePartners', () => ({
  usePartnersStatus: () => statusState,
  useDossierPartnerExchanges: () => exchangesState,
  useOfpraConsultation: () => ({
    mutate: ofpraMutate,
    reset: vi.fn(),
    isPending: false,
    error: null,
  }),
  useDgfipConsultation: () => ({
    mutate: dgfipMutate,
    reset: vi.fn(),
    isPending: false,
    error: null,
  }),
}))

const exchange: PartnerExchangeSummary = {
  id: '11111111-1111-1111-1111-111111111111',
  dossierId: '22222222-2222-2222-2222-222222222222',
  partner: 'OFPRA',
  status: 'FOUND',
  resultCode: 'OK',
  resultLabel: 'Référence connue',
  createdAt: '2026-06-02T10:00:00Z',
}

function renderPanel() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <PartnersPanel
        dossierId="22222222-2222-2222-2222-222222222222"
        usagerId="33333333-3333-3333-3333-333333333333"
      />
    </QueryClientProvider>,
  )
}

describe('PartnersPanel', () => {
  beforeEach(() => {
    authState.user = { role: 'ROLE_AGENT' }
    statusState.data = null
    statusState.isLoading = false
    statusState.isSuccess = true
    exchangesState.data = {
      page: {
        content: [exchange],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
      },
      unavailable: false,
    }
    exchangesState.isLoading = false
    exchangesState.error = null
    ofpraMutate.mockReset()
    dgfipMutate.mockReset()
  })

  it('shows disclaimer, exchanges and launches consultations for AGENT', async () => {
    const user = userEvent.setup()
    renderPanel()

    expect(screen.getByTestId('partners-panel')).toBeInTheDocument()
    expect(screen.getByText(/aucune décision automatique/i)).toBeInTheDocument()
    expect(screen.getByText(/Référence connue/i)).toBeInTheDocument()
    expect(screen.queryByTestId('partners-status')).not.toBeInTheDocument()

    await user.click(screen.getByTestId('partners-ofpra-consult'))
    expect(ofpraMutate).toHaveBeenCalledWith({
      dossierId: '22222222-2222-2222-2222-222222222222',
      usagerId: '33333333-3333-3333-3333-333333333333',
    })

    await user.click(screen.getByTestId('partners-dgfip-consult'))
    expect(dgfipMutate).toHaveBeenCalledWith({
      dossierId: '22222222-2222-2222-2222-222222222222',
      usagerId: '33333333-3333-3333-3333-333333333333',
    })
  })

  it('shows enabled/provider status for ADMIN', () => {
    authState.user = { role: 'ROLE_ADMIN' }
    statusState.data = {
      enabled: true,
      provider: 'stub',
      ofpra: { enabled: true },
      dgfip: { enabled: false },
    }
    renderPanel()

    expect(screen.getByTestId('partners-status')).toBeInTheDocument()
    expect(screen.getByText(/Fournisseur : stub/i)).toBeInTheDocument()
    expect(screen.getByText(/OFPRA : Activé/i)).toBeInTheDocument()
  })

  it('handles unavailable / 404 gracefully', () => {
    exchangesState.data = {
      page: {
        content: [],
        page: 0,
        size: 20,
        totalElements: 0,
        totalPages: 0,
      },
      unavailable: true,
    }
    renderPanel()

    expect(screen.getByTestId('partners-unavailable')).toBeInTheDocument()
    expect(screen.getByTestId('partners-ofpra-consult')).toBeDisabled()
    expect(screen.getByTestId('partners-dgfip-consult')).toBeDisabled()
  })

  it('hides panel for CAISSIER', () => {
    authState.user = { role: 'ROLE_CAISSIER' }
    const { container } = renderPanel()
    expect(container).toBeEmptyDOMElement()
  })

  it('shows empty exchanges state', () => {
    exchangesState.data = {
      page: {
        content: [],
        page: 0,
        size: 20,
        totalElements: 0,
        totalPages: 0,
      },
      unavailable: false,
    }
    renderPanel()
    expect(screen.getByText(/Aucun échange partenaire/i)).toBeInTheDocument()
  })
})

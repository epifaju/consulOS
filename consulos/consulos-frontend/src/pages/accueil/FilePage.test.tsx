import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { FilePage } from '@/pages/accueil/FilePage'
import type { FileTicket } from '@/types/fileAttente'
import type { UserProfile } from '@/types/user'

const { authState, fileState, mutations } = vi.hoisted(() => {
  const authState = {
    user: null as UserProfile | null,
  }
  const fileState = {
    data: [] as FileTicket[],
    isLoading: false,
    isError: false,
  }
  const mutations = {
    appeler: vi.fn(),
    prendre: vi.fn(),
    terminer: vi.fn(),
    annuler: vi.fn(),
    noShow: vi.fn(),
    updatePriorite: vi.fn(),
  }
  return { authState, fileState, mutations }
})

vi.mock('@/stores/authStore', () => {
  const useAuthStore = (selector: (s: typeof authState) => unknown) => selector(authState)
  return { useAuthStore }
})

vi.mock('@/hooks/useFileAttente', () => ({
  useFileAttente: () => fileState,
  useCreateFileTicket: () => ({ mutate: vi.fn(), isPending: false }),
  useAppelerFileTicket: () => ({ mutate: mutations.appeler }),
  usePrendreFileTicket: () => ({ mutate: mutations.prendre }),
  useTerminerFileTicket: () => ({ mutate: mutations.terminer }),
  useAnnulerFileTicket: () => ({ mutate: mutations.annuler }),
  useNoShowFileTicket: () => ({ mutate: mutations.noShow }),
  useUpdateFileTicketPriorite: () => ({ mutate: mutations.updatePriorite }),
}))

vi.mock('@/hooks/use-toast', () => ({
  useToast: () => ({ toast: vi.fn() }),
}))

vi.mock('@/components/accueil/CreateFileTicketDialog', () => ({
  CreateFileTicketDialog: () => null,
  default: () => null,
}))

const ticket: FileTicket = {
  id: '11111111-1111-1111-1111-111111111111',
  numeroJour: 3,
  dateFile: '2026-05-10',
  statut: 'EN_ATTENTE',
  typeService: 'Passeport',
  priorite: 0,
  nomAffiche: 'Awa Diallo',
  guichet: 'G1',
}

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <FilePage />
    </QueryClientProvider>,
  )
}

describe('FilePage', () => {
  beforeEach(() => {
    authState.user = {
      id: 'u1',
      email: 'agent@consulos.local',
      nom: 'Camara',
      prenom: 'Mamadou',
      role: 'ROLE_AGENT',
      organisationId: 'org-1',
    }
    fileState.data = [ticket]
    fileState.isLoading = false
    fileState.isError = false
    Object.values(mutations).forEach((fn) => fn.mockReset())
  })

  it('renders tickets and agent call actions', async () => {
    const user = userEvent.setup()
    renderPage()
    expect(screen.getByTestId('file-attente-page')).toBeInTheDocument()
    expect(screen.getByText('#3')).toBeInTheDocument()
    expect(screen.getByText('Awa Diallo')).toBeInTheDocument()
    expect(screen.queryByTestId('file-create-ticket')).not.toBeInTheDocument()

    await user.click(screen.getByTestId(`file-appeler-${ticket.id}`))
    expect(mutations.appeler).toHaveBeenCalledWith(ticket.id, expect.any(Object))
  })

  it('shows create button for ACCUEIL and empty state', () => {
    authState.user = {
      id: 'u2',
      email: 'accueil@consulos.local',
      nom: 'Sow',
      prenom: 'Fatou',
      role: 'ROLE_ACCUEIL',
      organisationId: 'org-1',
    }
    fileState.data = []
    renderPage()
    expect(screen.getByTestId('file-create-ticket')).toBeInTheDocument()
    expect(screen.getByTestId('file-empty')).toBeInTheDocument()
  })
})

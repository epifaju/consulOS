import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuditRetentionPanel } from '@/components/admin/AuditRetentionPanel'
import type { PageResponse } from '@/types/audit'
import type { AuditRetentionConfig, AuditRetentionRun } from '@/types/auditRetention'

function emptyRunsPage(content: AuditRetentionRun[] = []): PageResponse<AuditRetentionRun> {
  return {
    content,
    page: 0,
    size: 20,
    totalElements: content.length,
    totalPages: content.length > 0 ? 1 : 0,
  }
}

const { authState, configState, runsState, updateMutate, purgeMutate } = vi.hoisted(() => ({
  authState: { user: { role: 'ROLE_ADMIN' } as { role: string } | null },
  configState: {
    data: { retentionYears: 5 } as AuditRetentionConfig | undefined,
    isLoading: false,
  },
  runsState: {
    data: {
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
    } as PageResponse<AuditRetentionRun>,
    isLoading: false,
  },
  updateMutate: vi.fn(),
  purgeMutate: vi.fn(),
}))

vi.mock('@/stores/authStore', () => ({
  useAuthStore: (selector: (state: typeof authState) => unknown) => selector(authState),
}))

vi.mock('@/hooks/useAuditRetention', () => ({
  useAuditRetention: () => configState,
  useAuditRetentionRuns: () => runsState,
  useUpdateAuditRetention: () => ({
    mutate: updateMutate,
    isPending: false,
  }),
  usePurgeAuditRetention: () => ({
    mutate: purgeMutate,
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
      <AuditRetentionPanel />
    </QueryClientProvider>,
  )
}

describe('AuditRetentionPanel', () => {
  beforeEach(() => {
    authState.user = { role: 'ROLE_ADMIN' }
    configState.data = { retentionYears: 5 }
    configState.isLoading = false
    runsState.data = emptyRunsPage([
      {
        id: 'run-1',
        dryRun: true,
        candidatesCount: 12,
        deletedCount: 0,
        triggeredBy: 'ADMIN',
        triggeredByUserId: 'user-1',
        startedAt: '2024-01-01T00:00:00Z',
        finishedAt: '2024-01-01T00:01:00Z',
      },
    ])
    runsState.isLoading = false
    updateMutate.mockReset()
    purgeMutate.mockReset()
  })

  it('rend la config et l’historique pour ADMIN', async () => {
    renderPanel()
    expect(screen.getByText(/append-only/i)).toBeInTheDocument()
    await waitFor(() => {
      expect(screen.getByDisplayValue('5')).toBeInTheDocument()
    })
    expect(screen.getByRole('button', { name: /Simulation \(dry-run\)/i })).toBeInTheDocument()
    expect(screen.getByText(/Administrateur/i)).toBeInTheDocument()
    expect(screen.getByText(/12 candidat/i)).toBeInTheDocument()
  })

  it('enregistre les années de rétention', async () => {
    const user = userEvent.setup()
    renderPanel()
    await waitFor(() => expect(screen.getByDisplayValue('5')).toBeInTheDocument())
    const input = screen.getByLabelText(/Années de rétention/i)
    await user.clear(input)
    await user.type(input, '7')
    await user.click(screen.getByRole('button', { name: /Enregistrer/i }))
    expect(updateMutate).toHaveBeenCalledWith(
      { retentionYears: 7 },
      expect.any(Object),
    )
  })

  it('ouvre la confirmation de purge', async () => {
    const user = userEvent.setup()
    renderPanel()
    await user.click(screen.getByRole('button', { name: /^Purger$/i }))
    expect(screen.getByRole('heading', { name: /Confirmer la purge/i })).toBeInTheDocument()
  })

  it('confirme une simulation dry-run sans purge réelle', async () => {
    const user = userEvent.setup()
    purgeMutate.mockImplementation(
      (
        _payload: { dryRun: boolean },
        options?: {
          onSuccess?: (response: {
            data: { data: { candidatesCount: number; deletedCount: number; runId: string } }
          }) => void
        },
      ) => {
        options?.onSuccess?.({
          data: { data: { candidatesCount: 3, deletedCount: 0, runId: 'run-dry' } },
        })
      },
    )
    renderPanel()
    await user.click(screen.getByRole('button', { name: /Simulation \(dry-run\)/i }))
    expect(screen.getByRole('heading', { name: /simulation|dry-run|confirmer/i })).toBeInTheDocument()
    const confirmButtons = screen.getAllByRole('button', { name: /Simulation \(dry-run\)/i })
    await user.click(confirmButtons[confirmButtons.length - 1]!)
    await waitFor(() => {
      expect(purgeMutate).toHaveBeenCalledWith(
        { dryRun: true },
        expect.any(Object),
      )
    })
  })

  it('bloque l’UI hors rôle ADMIN', () => {
    authState.user = { role: 'ROLE_SUPERVISEUR' }
    renderPanel()
    expect(screen.getByText(/Réservé aux administrateurs/i)).toBeInTheDocument()
    expect(screen.queryByLabelText(/Années de rétention/i)).toBeNull()
  })
})

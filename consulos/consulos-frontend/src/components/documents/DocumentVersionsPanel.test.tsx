import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { DocumentVersionsPanel } from '@/components/documents/DocumentVersionsPanel'
import type { DocumentVersion } from '@/types/document'

const {
  authState,
  versionsState,
  downloadMutate,
  restoreMutate,
} = vi.hoisted(() => ({
  authState: { user: { role: 'ROLE_AGENT' } as { role: string } | null },
  versionsState: {
    data: [] as DocumentVersion[],
    isLoading: false,
    isError: false,
  },
  downloadMutate: vi.fn(),
  restoreMutate: vi.fn(),
}))

vi.mock('@/stores/authStore', () => ({
  useAuthStore: (selector: (state: typeof authState) => unknown) => selector(authState),
}))

vi.mock('@/hooks/useDocuments', () => ({
  useDocumentVersions: () => versionsState,
  useDownloadDocumentVersion: () => ({ mutate: downloadMutate, isPending: false }),
  useRestoreDocumentVersion: () => ({ mutate: restoreMutate, isPending: false }),
}))

vi.mock('@/hooks/use-toast', () => ({
  toast: vi.fn(),
}))

const versions: DocumentVersion[] = [
  {
    documentId: '11111111-1111-1111-1111-111111111111',
    versionNumber: 2,
    nomOriginal: 'passeport-v2.pdf',
    mimeType: 'application/pdf',
    tailleOctets: 2048,
    createdAt: '2026-06-02T10:00:00Z',
    createdBy: '22222222-2222-2222-2222-222222222222',
    isCurrent: true,
  },
  {
    documentId: '11111111-1111-1111-1111-111111111111',
    versionNumber: 1,
    nomOriginal: 'passeport-v1.pdf',
    mimeType: 'application/pdf',
    tailleOctets: 1024,
    createdAt: '2026-06-01T10:00:00Z',
    createdBy: '22222222-2222-2222-2222-222222222222',
    isCurrent: false,
  },
]

function renderPanel() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <DocumentVersionsPanel documentId="11111111-1111-1111-1111-111111111111" />
    </QueryClientProvider>,
  )
}

describe('DocumentVersionsPanel', () => {
  beforeEach(() => {
    authState.user = { role: 'ROLE_AGENT' }
    versionsState.data = versions
    versionsState.isLoading = false
    versionsState.isError = false
    downloadMutate.mockReset()
    restoreMutate.mockReset()
    vi.spyOn(window, 'confirm').mockReturnValue(true)
  })

  it('lists versions and downloads / restores for AGENT', async () => {
    const user = userEvent.setup()
    renderPanel()

    expect(screen.getByText(/Historique des versions/i)).toBeInTheDocument()
    expect(screen.getByText(/Version 2/i)).toBeInTheDocument()
    expect(screen.getByText(/Courante/i)).toBeInTheDocument()
    expect(screen.getByText(/Version 1/i)).toBeInTheDocument()

    const downloadButtons = screen.getAllByRole('button', { name: /Télécharger/i })
    await user.click(downloadButtons[1]!)
    expect(downloadMutate).toHaveBeenCalledWith(
      {
        documentId: '11111111-1111-1111-1111-111111111111',
        versionNumber: 1,
      },
      expect.any(Object),
    )

    await user.click(screen.getByRole('button', { name: /Restaurer/i }))
    expect(window.confirm).toHaveBeenCalled()
    expect(restoreMutate).toHaveBeenCalledWith(
      {
        documentId: '11111111-1111-1111-1111-111111111111',
        versionNumber: 1,
      },
      expect.any(Object),
    )
  })

  it('hides panel for CAISSIER (no list)', () => {
    authState.user = { role: 'ROLE_CAISSIER' }
    const { container } = renderPanel()
    expect(container).toBeEmptyDOMElement()
  })

  it('shows empty state', async () => {
    versionsState.data = []
    renderPanel()
    expect(await screen.findByText(/Aucune version archivée/i)).toBeInTheDocument()
  })

  it('does not restore without confirm', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false)
    const user = userEvent.setup()
    renderPanel()
    await user.click(screen.getByRole('button', { name: /Restaurer/i }))
    await waitFor(() => {
      expect(restoreMutate).not.toHaveBeenCalled()
    })
  })
})

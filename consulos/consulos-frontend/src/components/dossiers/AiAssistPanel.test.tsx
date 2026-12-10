import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AiAssistPanel } from '@/components/dossiers/AiAssistPanel'
import type { AiAssist, AiStatus } from '@/types/ai'

const {
  authState,
  statusState,
  summaryMutate,
  commentMutate,
  draftMutate,
  insertMutate,
  toastMock,
} = vi.hoisted(() => ({
  authState: { user: { role: 'ROLE_AGENT' } as { role: string } | null },
  statusState: {
    data: null as AiStatus | null,
    isLoading: false,
    isSuccess: true,
  },
  summaryMutate: vi.fn(),
  commentMutate: vi.fn(),
  draftMutate: vi.fn(),
  insertMutate: vi.fn(),
  toastMock: vi.fn(),
}))

vi.mock('@/stores/authStore', () => ({
  useAuthStore: (selector: (state: typeof authState) => unknown) => selector(authState),
}))

vi.mock('@/hooks/useAiAssist', () => ({
  useAiStatus: () => statusState,
  useAiSummary: () => ({ mutate: summaryMutate, isPending: false }),
  useAiCommentSuggestion: () => ({ mutate: commentMutate, isPending: false }),
  useAiDraftHelp: () => ({ mutate: draftMutate, isPending: false }),
}))

vi.mock('@/hooks/useDossiers', () => ({
  useAddDossierCommentaire: () => ({ mutate: insertMutate, isPending: false }),
}))

vi.mock('@/hooks/use-toast', () => ({
  toast: (...args: unknown[]) => toastMock(...args),
}))

const assistResult: AiAssist = {
  requestId: 'req-1',
  dossierId: '22222222-2222-2222-2222-222222222222',
  kind: 'COMMENT_SUGGESTION',
  text: 'Merci de fournir la pièce manquante.',
  provider: 'mock',
  model: 'mock',
  createdAt: '2026-06-02T10:00:00Z',
  disclaimer: 'Aide uniquement',
}

function renderPanel() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <AiAssistPanel dossierId="22222222-2222-2222-2222-222222222222" />
    </QueryClientProvider>,
  )
}

function axiosApiError(errorCode: string, status = 400): AxiosError {
  return new AxiosError('fail', undefined, undefined, undefined, {
    status,
    statusText: 'Error',
    headers: {},
    config: { headers: {} } as never,
    data: {
      success: false,
      data: null,
      message: errorCode,
      errorCode,
      timestamp: '2026-06-02T10:00:00Z',
    },
  })
}

describe('AiAssistPanel', () => {
  beforeEach(() => {
    authState.user = { role: 'ROLE_AGENT' }
    statusState.data = null
    statusState.isLoading = false
    statusState.isSuccess = true
    summaryMutate.mockReset()
    commentMutate.mockReset()
    draftMutate.mockReset()
    insertMutate.mockReset()
    toastMock.mockReset()
  })

  it('shows assistive disclaimer and runs summary / comment suggestion', async () => {
    const user = userEvent.setup()
    commentMutate.mockImplementation((_body, options) => {
      options?.onSuccess?.(assistResult)
    })
    renderPanel()

    expect(screen.getByTestId('ai-assist-panel')).toBeInTheDocument()
    expect(screen.getByText(/Aide à la rédaction uniquement/i)).toBeInTheDocument()
    expect(screen.queryByTestId('ai-status')).not.toBeInTheDocument()

    await user.click(screen.getByTestId('ai-summary'))
    expect(summaryMutate).toHaveBeenCalledWith(
      { locale: 'fr' },
      expect.objectContaining({ onSuccess: expect.any(Function) }),
    )

    await user.click(screen.getByTestId('ai-comment-suggestion'))
    expect(commentMutate).toHaveBeenCalled()
    expect(screen.getByTestId('ai-result')).toHaveTextContent(
      'Merci de fournir la pièce manquante.',
    )
  })

  it('inserts suggestion via existing commentaires API (no auto)', async () => {
    const user = userEvent.setup()
    commentMutate.mockImplementation((_body, options) => {
      options?.onSuccess?.(assistResult)
    })
    insertMutate.mockImplementation((_contenu, options) => {
      options?.onSuccess?.()
    })
    renderPanel()

    await user.click(screen.getByTestId('ai-comment-suggestion'))
    await user.click(screen.getByTestId('ai-insert'))

    expect(insertMutate).toHaveBeenCalledWith(
      'Merci de fournir la pièce manquante.',
      expect.any(Object),
    )
    expect(toastMock).toHaveBeenCalled()
  })

  it('displays AI_DECISION_FORBIDDEN and AI_EXTERNAL_BLOCKED', async () => {
    const user = userEvent.setup()
    summaryMutate.mockImplementation((_body, options) => {
      options?.onError?.(axiosApiError('AI_DECISION_FORBIDDEN'))
    })
    renderPanel()
    await user.click(screen.getByTestId('ai-summary'))
    expect(screen.getByTestId('ai-error')).toHaveTextContent(/AI_DECISION_FORBIDDEN/i)

    commentMutate.mockImplementation((_body, options) => {
      options?.onError?.(axiosApiError('AI_EXTERNAL_BLOCKED', 503))
    })
    await user.click(screen.getByTestId('ai-comment-suggestion'))
    expect(screen.getByTestId('ai-error')).toHaveTextContent(/AI_EXTERNAL_BLOCKED/i)
  })

  it('handles disabled / 404 status for SUPERVISEUR', () => {
    authState.user = { role: 'ROLE_SUPERVISEUR' }
    statusState.data = null
    statusState.isSuccess = true
    renderPanel()
    expect(screen.getByTestId('ai-unavailable')).toBeInTheDocument()
    expect(screen.getByTestId('ai-summary')).toBeDisabled()
  })

  it('shows provider status when AI enabled for ADMIN', () => {
    authState.user = { role: 'ROLE_ADMIN' }
    statusState.data = {
      enabled: true,
      provider: 'mock',
      allowExternal: false,
      capabilities: ['SUMMARY'],
    }
    renderPanel()
    expect(screen.getByTestId('ai-status')).toBeInTheDocument()
    expect(screen.getByText(/Fournisseur : mock/i)).toBeInTheDocument()
    expect(screen.getByTestId('ai-summary')).not.toBeDisabled()
  })

  it('hides panel for ACCUEIL', () => {
    authState.user = { role: 'ROLE_ACCUEIL' }
    const { container } = renderPanel()
    expect(container).toBeEmptyDOMElement()
  })
})

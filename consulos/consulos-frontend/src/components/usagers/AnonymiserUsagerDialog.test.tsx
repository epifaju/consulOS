import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AnonymiserUsagerDialog } from '@/components/usagers/AnonymiserUsagerDialog'

const { mutate, toastMock } = vi.hoisted(() => ({
  mutate: vi.fn(),
  toastMock: vi.fn(),
}))

vi.mock('@/hooks/useUsagers', () => ({
  useAnonymiserUsager: () => ({
    mutate,
    isPending: false,
    reset: vi.fn(),
  }),
}))

vi.mock('@/hooks/use-toast', () => ({
  toast: (...args: unknown[]) => toastMock(...args),
}))

function renderDialog(open = true) {
  const onOpenChange = vi.fn()
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={queryClient}>
      <AnonymiserUsagerDialog usagerId="u1" open={open} onOpenChange={onOpenChange} />
    </QueryClientProvider>,
  )
  return { onOpenChange }
}

describe('AnonymiserUsagerDialog', () => {
  beforeEach(() => {
    mutate.mockReset()
    toastMock.mockReset()
  })

  it('opens and rejects a motif that is too short', async () => {
    const user = userEvent.setup()
    renderDialog(true)

    expect(screen.getByRole('heading', { name: /Anonymiser cet usager/i })).toBeInTheDocument()
    expect(screen.getByText(/irréversible/i)).toBeInTheDocument()

    await user.type(screen.getByLabelText(/Motif/i), 'tropcourt')
    await user.click(screen.getByRole('button', { name: /Anonymiser \(RGPD\)/i }))

    expect(await screen.findByRole('alert')).toHaveTextContent(/10 et 500/i)
    expect(mutate).not.toHaveBeenCalled()
  })

  it('calls the mutation on valid motif and closes on success', async () => {
    const user = userEvent.setup()
    mutate.mockImplementation((_motif: string, options?: { onSuccess?: () => void }) => {
      options?.onSuccess?.()
    })
    const { onOpenChange } = renderDialog(true)

    await user.type(
      screen.getByLabelText(/Motif/i),
      'Demande RGPD de la personne concernée',
    )
    await user.click(screen.getByRole('button', { name: /Anonymiser \(RGPD\)/i }))

    await waitFor(() => {
      expect(mutate).toHaveBeenCalledWith(
        'Demande RGPD de la personne concernée',
        expect.objectContaining({ onSuccess: expect.any(Function) }),
      )
    })
    expect(toastMock).toHaveBeenCalledWith(
      expect.objectContaining({ title: expect.stringMatching(/anonymisé/i) }),
    )
    expect(onOpenChange).toHaveBeenCalledWith(false)
  })
})

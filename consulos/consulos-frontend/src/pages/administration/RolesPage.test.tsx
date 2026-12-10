import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { RolesPage } from '@/pages/administration/RolesPage'
import type { Role } from '@/types/admin'

const { updateMutate, roles } = vi.hoisted(() => ({
  updateMutate: vi.fn(),
  roles: [
    {
      id: 'r1',
      code: 'ROLE_AGENT',
      libelle: 'Agent',
      permissions: ['usagers:read', 'dossiers:write'],
    },
    {
      id: 'r2',
      code: 'ROLE_ADMIN',
      libelle: 'Administrateur',
      permissions: ['admin:write'],
    },
  ] satisfies Role[],
}))

vi.mock('@/hooks/useAdmin', () => ({
  useAdminRoles: () => ({
    data: roles,
    isLoading: false,
  }),
  useUpdateRole: () => ({
    mutate: updateMutate,
    isPending: false,
  }),
}))

vi.mock('@/hooks/use-toast', () => ({
  toast: vi.fn(),
}))

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={queryClient}>
      <RolesPage />
    </QueryClientProvider>,
  )
}

describe('RolesPage', () => {
  beforeEach(() => {
    updateMutate.mockReset()
  })

  it('renders editable roles without readonly message', () => {
    renderPage()
    expect(screen.getByText(/Rôles et permissions/i)).toBeInTheDocument()
    expect(screen.queryByText(/lecture seule/i)).not.toBeInTheDocument()
    expect(screen.getAllByText(/code du rôle est figé/i).length).toBeGreaterThan(0)
    expect(screen.getByDisplayValue('ROLE_AGENT')).toHaveAttribute('readonly')
    expect(screen.getByDisplayValue('Agent')).toBeInTheDocument()
    expect(screen.getByLabelText('usagers:read', { selector: '#role-r1-usagers\\:read' })).toBeChecked()
  })

  it('saves libelle and permissions via PUT contract', async () => {
    const user = userEvent.setup()
    renderPage()

    const agentCard = screen.getByDisplayValue('ROLE_AGENT').closest('.rounded-lg')
    expect(agentCard).toBeTruthy()
    const card = within(agentCard as HTMLElement)

    const libelleInput = card.getByDisplayValue('Agent')
    await user.clear(libelleInput)
    await user.type(libelleInput, 'Agent consulaire')

    await user.click(card.getByLabelText('usagers:read'))
    await user.click(card.getByLabelText('documents:read'))
    await user.click(card.getByRole('button', { name: /^Enregistrer$/i }))

    expect(updateMutate).toHaveBeenCalledWith(
      {
        id: 'r1',
        dto: {
          libelle: 'Agent consulaire',
          permissions: expect.arrayContaining(['dossiers:write', 'documents:read']),
        },
      },
      expect.any(Object),
    )
    const dto = updateMutate.mock.calls[0]![0].dto as { permissions: string[] }
    expect(dto.permissions).not.toContain('usagers:read')
  })
})

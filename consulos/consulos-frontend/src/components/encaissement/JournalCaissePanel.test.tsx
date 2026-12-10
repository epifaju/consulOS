import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { JournalCaissePanel } from '@/components/encaissement/JournalCaissePanel'

const { exportExcelMutate, exportCsvMutate, journalState } = vi.hoisted(() => ({
  exportExcelMutate: vi.fn(),
  exportCsvMutate: vi.fn(),
  journalState: {
    data: {
      date: '2024-03-15',
      parMode: [{ modePaiement: 'ESPECES', nombreTransactions: 2, total: 100 }],
      nombreTransactions: 2,
      montantTotalPercu: 100,
    },
    isLoading: false,
  },
}))

vi.mock('@/hooks/useEncaissements', () => ({
  useJournalCaisse: () => journalState,
}))

vi.mock('@/hooks/useEncaissementExports', () => ({
  useExportJournalExcel: () => ({ mutate: exportExcelMutate, isPending: false }),
  useExportJournalCsv: () => ({ mutate: exportCsvMutate, isPending: false }),
}))

function renderPanel() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={queryClient}>
      <JournalCaissePanel date="2024-03-15" />
    </QueryClientProvider>,
  )
}

describe('JournalCaissePanel', () => {
  beforeEach(() => {
    exportExcelMutate.mockReset()
    exportCsvMutate.mockReset()
  })

  it('renders journal rows and exports excel + csv', async () => {
    const user = userEvent.setup()
    renderPanel()

    expect(screen.getByText(/Journal de caisse/i)).toBeInTheDocument()
    expect(screen.getByText(/Espèces/i)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Exporter Excel/i }))
    expect(exportExcelMutate).toHaveBeenCalledWith({
      dateDebut: '2024-03-15',
      dateFin: '2024-03-15',
    })

    await user.click(screen.getByRole('button', { name: /Exporter CSV/i }))
    expect(exportCsvMutate).toHaveBeenCalledWith({
      dateDebut: '2024-03-15',
      dateFin: '2024-03-15',
    })
  })
})

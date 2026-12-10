import { describe, expect, it, vi } from 'vitest'
import { fileAttenteKeys } from '@/hooks/useFileAttente'

vi.mock('@/services/fileAttenteService', () => ({
  fileAttenteService: {
    list: vi.fn(),
    create: vi.fn(),
    appeler: vi.fn(),
    prendre: vi.fn(),
    terminer: vi.fn(),
    annuler: vi.fn(),
    noShow: vi.fn(),
    updatePriorite: vi.fn(),
  },
}))

describe('useFileAttente keys', () => {
  it('builds stable query keys for list invalidation', () => {
    expect(fileAttenteKeys.all).toEqual(['file-attente'])
    expect(fileAttenteKeys.list({ statut: 'EN_ATTENTE' })).toEqual([
      'file-attente',
      'list',
      { statut: 'EN_ATTENTE' },
    ])
    expect(fileAttenteKeys.list()).toEqual(['file-attente', 'list', undefined])
  })
})

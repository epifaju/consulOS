import { beforeEach, describe, expect, it, vi } from 'vitest'
import { usagerService } from '@/services/usagerService'

const { post } = vi.hoisted(() => ({
  post: vi.fn(),
}))

vi.mock('@/lib/apiClient', () => ({
  apiClient: {
    post: (...args: unknown[]) => post(...args),
    get: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
  },
}))

describe('usagerService.doublons', () => {
  beforeEach(() => {
    post.mockReset()
    post.mockResolvedValue({ data: { data: [] } })
  })

  it('POST /usagers/doublons/search avec body JSON (pas de query)', async () => {
    const body = {
      nom: 'Camara',
      prenom: 'Mamadou',
      dateNaissance: '1985-05-05',
      nationalite: 'GNB',
      numeroDocument: 'CNI-99',
      excludeId: 'dddddddd-dddd-4ddd-8ddd-dddddddddddd',
    }

    await usagerService.doublons(body)

    expect(post).toHaveBeenCalledWith('/usagers/doublons/search', body)
    expect(post).not.toHaveBeenCalledWith(
      expect.stringContaining('?'),
      expect.anything(),
    )
  })
})

import { beforeEach, describe, expect, it, vi } from 'vitest'
import { fileAttenteService } from '@/services/fileAttenteService'

const get = vi.fn()
const post = vi.fn()
const patch = vi.fn()

vi.mock('@/lib/apiClient', () => ({
  apiClient: {
    get: (...args: unknown[]) => get(...args),
    post: (...args: unknown[]) => post(...args),
    patch: (...args: unknown[]) => patch(...args),
  },
}))

describe('fileAttenteService', () => {
  beforeEach(() => {
    get.mockReset()
    post.mockReset()
    patch.mockReset()
  })

  it('lists tickets with optional filters', async () => {
    get.mockResolvedValue({ data: { data: [] } })
    await fileAttenteService.list({ statut: 'EN_ATTENTE' })
    expect(get).toHaveBeenCalledWith('/file-attente', { params: { statut: 'EN_ATTENTE' } })
  })

  it('creates a ticket with typeService and numeric priorite', async () => {
    post.mockResolvedValue({ data: { data: {} } })
    await fileAttenteService.create({ typeService: 'Passeport', priorite: 50 })
    expect(post).toHaveBeenCalledWith('/file-attente/tickets', {
      typeService: 'Passeport',
      priorite: 50,
    })
  })

  it('posts transition endpoints without annuler body', async () => {
    post.mockResolvedValue({ data: { data: {} } })
    await fileAttenteService.appeler('t1')
    await fileAttenteService.prendre('t1')
    await fileAttenteService.terminer('t1')
    await fileAttenteService.noShow('t1')
    await fileAttenteService.annuler('t1')
    expect(post).toHaveBeenCalledWith('/file-attente/tickets/t1/appeler')
    expect(post).toHaveBeenCalledWith('/file-attente/tickets/t1/prendre')
    expect(post).toHaveBeenCalledWith('/file-attente/tickets/t1/terminer')
    expect(post).toHaveBeenCalledWith('/file-attente/tickets/t1/no-show')
    const annulerCall = post.mock.calls.find(
      (call) => call[0] === '/file-attente/tickets/t1/annuler',
    )
    expect(annulerCall).toEqual(['/file-attente/tickets/t1/annuler'])
  })

  it('patches priorité as integer 0–100', async () => {
    patch.mockResolvedValue({ data: { data: {} } })
    await fileAttenteService.updatePriorite('t1', { priorite: 50 })
    expect(patch).toHaveBeenCalledWith('/file-attente/tickets/t1/priorite', { priorite: 50 })
  })
})

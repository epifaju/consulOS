import { useMemo, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Plus } from 'lucide-react'
import { CreateFileTicketDialog } from '@/components/accueil/CreateFileTicketDialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { useToast } from '@/hooks/use-toast'
import {
  useAnnulerFileTicket,
  useAppelerFileTicket,
  useFileAttente,
  useNoShowFileTicket,
  usePrendreFileTicket,
  useTerminerFileTicket,
  useUpdateFileTicketPriorite,
} from '@/hooks/useFileAttente'
import { useAuthStore } from '@/stores/authStore'
import {
  FILE_PRIORITE_PRESETS,
  FILE_TICKET_STATUTS,
  prioriteNiveau,
  type FilePrioriteNiveau,
  type FileTicket,
  type FileTicketStatut,
} from '@/types/fileAttente'
import {
  canCallFileTicket,
  canCancelFileTicket,
  canCreateFileTicket,
  canPrioritizeFileTicket,
} from '@/utils/rolePermissions'
import { cn } from '@/lib/utils'

const ACTIVE_STATUTS: FileTicketStatut[] = ['EN_ATTENTE', 'APPELE', 'EN_SERVICE']

function prioriteBadgeClass(niveau: FilePrioriteNiveau): string {
  switch (niveau) {
    case 'URGENTE':
      return 'border-danger/40 bg-danger/10 text-danger'
    case 'HAUTE':
      return 'border-warning/40 bg-warning/10 text-warning'
    default:
      return 'border-primary/20 bg-primary-lighter text-primary'
  }
}

function statutBadgeClass(statut: FileTicketStatut): string {
  switch (statut) {
    case 'EN_ATTENTE':
      return 'border-accent/30 bg-light text-accent'
    case 'APPELE':
      return 'border-warning/40 bg-warning/10 text-warning'
    case 'EN_SERVICE':
      return 'border-success/40 bg-success/10 text-success'
    case 'TERMINE':
      return 'border-muted bg-muted text-muted-foreground'
    case 'ANNULE':
    case 'NO_SHOW':
      return 'border-danger/30 bg-danger/5 text-danger'
    default:
      return ''
  }
}

function sortTickets(tickets: FileTicket[]): FileTicket[] {
  return [...tickets].sort((a, b) => {
    const byPriorite = b.priorite - a.priorite
    if (byPriorite !== 0) return byPriorite
    return a.numeroJour - b.numeroJour
  })
}

function closestPrioritePreset(priorite: number): string {
  const exact = FILE_PRIORITE_PRESETS.find((p) => p.value === priorite)
  if (exact) return String(exact.value)
  return String(priorite)
}

export function FilePage() {
  const { t } = useTranslation('accueil')
  const { toast } = useToast()
  const role = useAuthStore((s) => s.user?.role)
  const [statutFilter, setStatutFilter] = useState<FileTicketStatut | 'ALL'>('ALL')
  const [createOpen, setCreateOpen] = useState(false)

  const listParams = statutFilter === 'ALL' ? undefined : { statut: statutFilter }
  const fileQuery = useFileAttente(listParams)

  const appeler = useAppelerFileTicket()
  const prendre = usePrendreFileTicket()
  const terminer = useTerminerFileTicket()
  const annuler = useAnnulerFileTicket()
  const noShow = useNoShowFileTicket()
  const updatePriorite = useUpdateFileTicketPriorite()

  const canCreate = canCreateFileTicket(role)
  const canCall = canCallFileTicket(role)
  const canCancel = canCancelFileTicket(role)
  const canPrioritize = canPrioritizeFileTicket(role)

  const tickets = useMemo(() => sortTickets(fileQuery.data ?? []), [fileQuery.data])

  const onAppeler = (id: string) => {
    appeler.mutate(id, {
      onSuccess: () => toast({ title: t('toasts.appeler') }),
    })
  }

  const onPrendre = (id: string) => {
    prendre.mutate(id, {
      onSuccess: () => toast({ title: t('toasts.prendre') }),
    })
  }

  const onTerminer = (id: string) => {
    terminer.mutate(id, {
      onSuccess: () => toast({ title: t('toasts.terminer') }),
    })
  }

  const onAnnuler = (id: string) => {
    annuler.mutate(id, {
      onSuccess: () => toast({ title: t('toasts.annuler') }),
    })
  }

  const onNoShow = (id: string) => {
    noShow.mutate(id, {
      onSuccess: () => toast({ title: t('toasts.noShow') }),
    })
  }

  const onPriorite = (id: string, priorite: number) => {
    updatePriorite.mutate(
      { id, dto: { priorite } },
      { onSuccess: () => toast({ title: t('toasts.priorite') }) },
    )
  }

  return (
    <div className="space-y-4" data-testid="file-attente-page">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <h1 className="text-2xl font-semibold text-primary">{t('file.title')}</h1>
        <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
          <Select
            value={statutFilter}
            onValueChange={(value) => setStatutFilter(value as FileTicketStatut | 'ALL')}
          >
            <SelectTrigger className="w-full sm:w-48" aria-label={t('file.filters.statut')}>
              <SelectValue placeholder={t('file.filters.statut')} />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="ALL">{t('file.filters.all')}</SelectItem>
              {FILE_TICKET_STATUTS.map((statut) => (
                <SelectItem key={statut} value={statut}>
                  {t(`statuts.${statut}`)}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          {canCreate && (
            <Button onClick={() => setCreateOpen(true)} data-testid="file-create-ticket">
              <Plus className="mr-2 h-4 w-4" />
              {t('actions.create')}
            </Button>
          )}
        </div>
      </div>

      {fileQuery.isLoading && (
        <p className="text-muted-foreground text-sm">{t('file.loading')}</p>
      )}
      {fileQuery.isError && (
        <p className="text-danger text-sm" role="alert">
          {t('file.error')}
        </p>
      )}

      {!fileQuery.isLoading && !fileQuery.isError && tickets.length === 0 && (
        <p className="text-muted-foreground text-sm" data-testid="file-empty">
          {t('file.empty')}
        </p>
      )}

      {tickets.length > 0 && (
        <div className="overflow-x-auto rounded-md border bg-white">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('file.columns.numero')}</TableHead>
                <TableHead>{t('file.columns.nom')}</TableHead>
                <TableHead className="hidden md:table-cell">{t('file.columns.typeService')}</TableHead>
                <TableHead>{t('file.columns.statut')}</TableHead>
                <TableHead>{t('file.columns.priorite')}</TableHead>
                <TableHead className="hidden lg:table-cell">{t('file.columns.guichet')}</TableHead>
                <TableHead>{t('file.columns.actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {tickets.map((ticket) => {
                const niveau = prioriteNiveau(ticket.priorite)
                return (
                  <TableRow key={ticket.id} data-testid={`file-ticket-${ticket.id}`}>
                    <TableCell className="font-medium">#{ticket.numeroJour}</TableCell>
                    <TableCell>{ticket.nomAffiche ?? '—'}</TableCell>
                    <TableCell className="hidden md:table-cell">{ticket.typeService}</TableCell>
                    <TableCell>
                      <Badge variant="outline" className={cn(statutBadgeClass(ticket.statut))}>
                        {t(`statuts.${ticket.statut}`)}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      {canPrioritize && ACTIVE_STATUTS.includes(ticket.statut) ? (
                        <Select
                          value={closestPrioritePreset(ticket.priorite)}
                          onValueChange={(value) => onPriorite(ticket.id, Number(value))}
                        >
                          <SelectTrigger
                            className="h-8 w-[9.5rem]"
                            aria-label={t('actions.priorite')}
                          >
                            <SelectValue />
                          </SelectTrigger>
                          <SelectContent>
                            {!FILE_PRIORITE_PRESETS.some((p) => p.value === ticket.priorite) && (
                              <SelectItem value={String(ticket.priorite)}>
                                {ticket.priorite} — {t(`priorites.${niveau}`)}
                              </SelectItem>
                            )}
                            {FILE_PRIORITE_PRESETS.map((p) => (
                              <SelectItem key={p.value} value={String(p.value)}>
                                {p.value} — {t(`priorites.${p.niveau}`)}
                              </SelectItem>
                            ))}
                          </SelectContent>
                        </Select>
                      ) : (
                        <Badge
                          variant="outline"
                          className={cn(prioriteBadgeClass(niveau))}
                          title={String(ticket.priorite)}
                        >
                          {ticket.priorite} · {t(`priorites.${niveau}`)}
                        </Badge>
                      )}
                    </TableCell>
                    <TableCell className="hidden lg:table-cell">{ticket.guichet ?? '—'}</TableCell>
                    <TableCell>
                      <div className="flex flex-wrap gap-1">
                        {canCall && ticket.statut === 'EN_ATTENTE' && (
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => onAppeler(ticket.id)}
                            data-testid={`file-appeler-${ticket.id}`}
                          >
                            {t('actions.appeler')}
                          </Button>
                        )}
                        {canCall && ticket.statut === 'APPELE' && (
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => onPrendre(ticket.id)}
                            data-testid={`file-prendre-${ticket.id}`}
                          >
                            {t('actions.prendre')}
                          </Button>
                        )}
                        {canCall && ticket.statut === 'EN_SERVICE' && (
                          <Button
                            size="sm"
                            onClick={() => onTerminer(ticket.id)}
                            data-testid={`file-terminer-${ticket.id}`}
                          >
                            {t('actions.terminer')}
                          </Button>
                        )}
                        {canCall && (ticket.statut === 'EN_ATTENTE' || ticket.statut === 'APPELE') && (
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => onNoShow(ticket.id)}
                            data-testid={`file-noshow-${ticket.id}`}
                          >
                            {t('actions.noShow')}
                          </Button>
                        )}
                        {canCancel && ACTIVE_STATUTS.includes(ticket.statut) && (
                          <Button
                            size="sm"
                            variant="ghost"
                            onClick={() => onAnnuler(ticket.id)}
                            data-testid={`file-annuler-${ticket.id}`}
                          >
                            {t('actions.annuler')}
                          </Button>
                        )}
                      </div>
                    </TableCell>
                  </TableRow>
                )
              })}
            </TableBody>
          </Table>
        </div>
      )}

      {canCreate && (
        <CreateFileTicketDialog open={createOpen} onOpenChange={setCreateOpen} />
      )}
    </div>
  )
}

export default FilePage

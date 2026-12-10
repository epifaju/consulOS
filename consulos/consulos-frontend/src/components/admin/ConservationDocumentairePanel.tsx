import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { toast } from '@/hooks/use-toast'
import {
  useConservationEcheances,
  useConservationPolitiques,
  useUpdateConservationPolitique,
} from '@/hooks/useConservation'
import { resolveApiErrorMessage } from '@/lib/apiErrors'
import { useAuthStore } from '@/stores/authStore'
import {
  CONSERVATION_DOCUMENT_TYPES,
  type ConservationPolitique,
} from '@/types/conservation'
import { canManageOrganisationRetention } from '@/utils/rolePermissions'

interface DraftRow {
  dureeMois: string
  actif: boolean
}

function buildDrafts(items: ConservationPolitique[]): Record<string, DraftRow> {
  const drafts: Record<string, DraftRow> = {}
  for (const type of CONSERVATION_DOCUMENT_TYPES) {
    const existing = items.find((item) => item.typeDocument === type)
    drafts[type] = {
      dureeMois: String(existing?.dureeMois ?? 60),
      actif: existing?.actif ?? true,
    }
  }
  for (const item of items) {
    if (!(item.typeDocument in drafts)) {
      drafts[item.typeDocument] = {
        dureeMois: String(item.dureeMois),
        actif: item.actif,
      }
    }
  }
  return drafts
}

export function ConservationDocumentairePanel() {
  const { t } = useTranslation('admin')
  const userRole = useAuthStore((state) => state.user?.role)
  const isAdmin = canManageOrganisationRetention(userRole)

  const politiquesQuery = useConservationPolitiques(isAdmin)
  const echeancesQuery = useConservationEcheances(isAdmin)
  const updateMutation = useUpdateConservationPolitique()

  const [drafts, setDrafts] = useState<Record<string, DraftRow>>({})

  useEffect(() => {
    if (politiquesQuery.data) {
      setDrafts(buildDrafts(politiquesQuery.data))
    }
  }, [politiquesQuery.data])

  if (!isAdmin) {
    return (
      <p className="text-muted-foreground text-sm" role="status">
        {t('conservation.adminOnly')}
      </p>
    )
  }

  const typeKeys = Object.keys(drafts)

  const saveRow = (typeDocument: string) => {
    const draft = drafts[typeDocument]
    if (!draft) return
    const dureeMois = Number.parseInt(draft.dureeMois, 10)
    if (!Number.isFinite(dureeMois) || dureeMois < 1 || dureeMois > 600) {
      toast({
        variant: 'destructive',
        title: t('conservation.invalidDuree'),
      })
      return
    }
    updateMutation.mutate(
      {
        typeDocument,
        dto: { dureeMois, actif: draft.actif },
      },
      {
        onSuccess: () => {
          toast({ title: t('conservation.saved') })
        },
        onError: (error) => {
          toast({
            variant: 'destructive',
            title: resolveApiErrorMessage(error),
          })
        },
      },
    )
  }

  const echeances = echeancesQuery.data?.content ?? []

  return (
    <div className="space-y-4">
      <p className="text-muted-foreground text-sm">{t('conservation.noAutoPurgeHint')}</p>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('conservation.politiquesTitle')}</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {politiquesQuery.isLoading && (
            <p className="text-muted-foreground text-sm">{t('conservation.loading')}</p>
          )}
          {!politiquesQuery.isLoading && typeKeys.length === 0 && (
            <p className="text-muted-foreground text-sm">{t('conservation.emptyPolitiques')}</p>
          )}
          {typeKeys.map((typeDocument) => {
            const draft = drafts[typeDocument]
            if (!draft) return null
            return (
              <div
                key={typeDocument}
                className="grid gap-3 rounded-md border border-border p-3 md:grid-cols-[1fr_8rem_auto_auto] md:items-end"
              >
                <div>
                  <p className="text-sm font-medium">
                    {t(`conservation.documentTypes.${typeDocument}`, {
                      defaultValue: typeDocument,
                    })}
                  </p>
                  <p className="text-muted-foreground text-xs">{typeDocument}</p>
                </div>
                <div className="space-y-1">
                  <Label htmlFor={`duree-${typeDocument}`}>
                    {t('conservation.fields.dureeMois')}
                  </Label>
                  <Input
                    id={`duree-${typeDocument}`}
                    type="number"
                    min={1}
                    max={600}
                    value={draft.dureeMois}
                    onChange={(event) =>
                      setDrafts((prev) => ({
                        ...prev,
                        [typeDocument]: {
                          ...prev[typeDocument],
                          dureeMois: event.target.value,
                          actif: prev[typeDocument]?.actif ?? true,
                        },
                      }))
                    }
                  />
                </div>
                <label className="flex items-center gap-2 text-sm">
                  <input
                    type="checkbox"
                    checked={draft.actif}
                    onChange={(event) =>
                      setDrafts((prev) => ({
                        ...prev,
                        [typeDocument]: {
                          dureeMois: prev[typeDocument]?.dureeMois ?? '60',
                          actif: event.target.checked,
                        },
                      }))
                    }
                  />
                  {t('conservation.fields.actif')}
                </label>
                <Button
                  type="button"
                  className="w-fit bg-primary"
                  disabled={updateMutation.isPending}
                  onClick={() => saveRow(typeDocument)}
                >
                  {t('actions.save')}
                </Button>
              </div>
            )
          })}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('conservation.echeancesTitle')}</CardTitle>
        </CardHeader>
        <CardContent className="space-y-2 text-sm">
          {echeancesQuery.isLoading && (
            <p className="text-muted-foreground">{t('conservation.loading')}</p>
          )}
          {!echeancesQuery.isLoading && echeances.length === 0 && (
            <p className="text-muted-foreground">{t('conservation.emptyEcheances')}</p>
          )}
          {echeances.map((item) => (
            <div
              key={`${item.documentId}-${item.echeanceAt}`}
              className="rounded-md border border-border p-3"
            >
              <p className="font-medium">
                {item.nomOriginal ?? item.documentId} ·{' '}
                {t(`conservation.documentTypes.${item.typeDocument}`, {
                  defaultValue: item.typeDocument,
                })}
              </p>
              <p className="text-muted-foreground text-xs">
                {t('conservation.echeanceAt')}: {item.echeanceAt}
                {item.dureeMoisAppliquee != null
                  ? ` · ${item.dureeMoisAppliquee} ${t('conservation.months')}`
                  : ''}
              </p>
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  )
}

export default ConservationDocumentairePanel

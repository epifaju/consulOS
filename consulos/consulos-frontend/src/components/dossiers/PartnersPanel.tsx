import { useTranslation } from 'react-i18next'
import { Building2 } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  useDgfipConsultation,
  useDossierPartnerExchanges,
  useOfpraConsultation,
  usePartnersStatus,
} from '@/hooks/usePartners'
import { getApiErrorCode, isFeatureUnavailable } from '@/lib/featureAvailability'
import { resolveApiErrorMessage } from '@/lib/apiErrors'
import { useAuthStore } from '@/stores/authStore'
import type { PartnerExchangeStatus } from '@/types/partners'
import { canUsePartners, canViewPartnersStatus } from '@/utils/rolePermissions'

interface PartnersPanelProps {
  dossierId: string
  usagerId: string
}

function resolvePartnerErrorMessage(
  error: unknown,
  t: (key: string) => string,
): string {
  const code = getApiErrorCode(error)
  if (code === 'PARTNER_DISABLED' || isFeatureUnavailable(error)) {
    return t('errors.disabled')
  }
  if (code === 'PARTNER_MISCONFIGURED') {
    return t('errors.misconfigured')
  }
  if (code === 'PARTNER_TIMEOUT') {
    return t('errors.timeout')
  }
  if (code === 'PARTNER_UPSTREAM_ERROR') {
    return t('errors.upstream')
  }
  return resolveApiErrorMessage(error) || t('errors.generic')
}

export function PartnersPanel({ dossierId, usagerId }: PartnersPanelProps) {
  const { t } = useTranslation('partners')
  const role = useAuthStore((s) => s.user?.role)
  const canUse = canUsePartners(role)
  const canViewStatus = canViewPartnersStatus(role)

  const statusQuery = usePartnersStatus(canViewStatus)
  const exchangesQuery = useDossierPartnerExchanges(dossierId, canUse)
  const ofpraMutation = useOfpraConsultation(dossierId)
  const dgfipMutation = useDgfipConsultation(dossierId)

  if (!canUse) {
    return null
  }

  const unavailable =
    exchangesQuery.data?.unavailable === true ||
    (canViewStatus && statusQuery.isSuccess && statusQuery.data === null)

  const status = statusQuery.data
  const exchanges = exchangesQuery.data?.page.content ?? []
  const actionError =
    ofpraMutation.error ?? dgfipMutation.error ?? exchangesQuery.error ?? null

  const handleOfpra = () => {
    ofpraMutation.reset()
    ofpraMutation.mutate({ dossierId, usagerId })
  }

  const handleDgfip = () => {
    dgfipMutation.reset()
    dgfipMutation.mutate({ dossierId, usagerId })
  }

  const statusLabel = (enabled: boolean) =>
    enabled ? t('status.enabled') : t('status.disabled')

  return (
    <Card data-testid="partners-panel">
      <CardHeader className="pb-3">
        <CardTitle className="flex items-center gap-2 text-base text-primary">
          <Building2 className="h-4 w-4" />
          {t('title')}
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        <p className="rounded-md border border-warning/40 bg-warning/5 px-3 py-2 text-sm text-warning">
          {t('disclaimer.manualOnly')}
        </p>

        {canViewStatus && (
          <div className="space-y-1 text-sm" data-testid="partners-status">
            <p className="text-muted-foreground text-xs">{t('status.label')}</p>
            {statusQuery.isLoading && (
              <p className="text-muted-foreground text-xs">{t('exchanges.loading')}</p>
            )}
            {status == null && !statusQuery.isLoading && (
              <p className="text-muted-foreground text-xs">{t('status.unavailable')}</p>
            )}
            {status && (
              <div className="flex flex-wrap gap-2">
                <Badge variant="outline">
                  {status.enabled ? t('status.enabled') : t('status.disabled')}
                </Badge>
                <Badge variant="outline">
                  {t('status.provider', { provider: status.provider })}
                </Badge>
                <Badge variant="outline">
                  {t('status.ofpra', { state: statusLabel(status.ofpra.enabled) })}
                </Badge>
                <Badge variant="outline">
                  {t('status.dgfip', { state: statusLabel(status.dgfip.enabled) })}
                </Badge>
              </div>
            )}
          </div>
        )}

        {unavailable && (
          <p className="text-muted-foreground text-sm" data-testid="partners-unavailable">
            {t('status.unavailable')}
          </p>
        )}

        <div className="flex flex-col gap-2 sm:flex-row">
          <Button
            type="button"
            size="sm"
            variant="outline"
            disabled={unavailable || ofpraMutation.isPending || dgfipMutation.isPending}
            onClick={handleOfpra}
            data-testid="partners-ofpra-consult"
          >
            {ofpraMutation.isPending ? t('actions.pending') : t('ofpra.consult')}
          </Button>
          <Button
            type="button"
            size="sm"
            variant="outline"
            disabled={unavailable || ofpraMutation.isPending || dgfipMutation.isPending}
            onClick={handleDgfip}
            data-testid="partners-dgfip-consult"
          >
            {dgfipMutation.isPending ? t('actions.pending') : t('dgfip.consult')}
          </Button>
        </div>

        {actionError && (
          <p className="text-danger text-sm" data-testid="partners-error">
            {resolvePartnerErrorMessage(actionError, t)}
          </p>
        )}

        <div className="space-y-2">
          <p className="text-sm font-medium">{t('exchanges.title')}</p>
          {exchangesQuery.isLoading && (
            <p className="text-muted-foreground text-xs">{t('exchanges.loading')}</p>
          )}
          {!exchangesQuery.isLoading && !unavailable && exchanges.length === 0 && (
            <p className="text-muted-foreground text-xs">{t('exchanges.empty')}</p>
          )}
          <ul className="space-y-2">
            {exchanges.map((exchange) => (
              <li
                key={exchange.id}
                className="rounded-md border px-3 py-2 text-sm"
                data-testid="partners-exchange-item"
              >
                <div className="flex flex-wrap items-center gap-2">
                  <Badge variant="secondary">{exchange.partner}</Badge>
                  <Badge variant="outline">
                    {t(`exchange.status.${exchange.status as PartnerExchangeStatus}`)}
                  </Badge>
                  <span className="text-muted-foreground text-xs">
                    {new Date(exchange.createdAt).toLocaleString()}
                  </span>
                </div>
                {exchange.resultLabel && (
                  <p className="mt-1 text-xs">
                    {t('exchanges.result')}: {exchange.resultLabel}
                  </p>
                )}
              </li>
            ))}
          </ul>
        </div>
      </CardContent>
    </Card>
  )
}

export default PartnersPanel

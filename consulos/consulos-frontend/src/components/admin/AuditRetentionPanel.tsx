import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { toast } from '@/hooks/use-toast'
import {
  useAuditRetention,
  useAuditRetentionRuns,
  usePurgeAuditRetention,
  useUpdateAuditRetention,
} from '@/hooks/useAuditRetention'
import { resolveApiErrorMessage } from '@/lib/apiErrors'
import { useAuthStore } from '@/stores/authStore'
import { canManageOrganisationRetention } from '@/utils/rolePermissions'

const retentionSchema = z.object({
  retentionYears: z.coerce.number().int().min(1).max(30),
})

type RetentionForm = z.infer<typeof retentionSchema>

type PurgeMode = 'dryRun' | 'purge' | null

export { retentionSchema }

export function AuditRetentionPanel() {
  const { t } = useTranslation('admin')
  const userRole = useAuthStore((state) => state.user?.role)
  const isAdmin = canManageOrganisationRetention(userRole)

  const configQuery = useAuditRetention(isAdmin)
  const runsQuery = useAuditRetentionRuns(isAdmin)
  const updateMutation = useUpdateAuditRetention()
  const purgeMutation = usePurgeAuditRetention()

  const [purgeMode, setPurgeMode] = useState<PurgeMode>(null)

  const form = useForm<RetentionForm>({
    resolver: zodResolver(retentionSchema),
    defaultValues: { retentionYears: 5 },
  })

  useEffect(() => {
    if (configQuery.data) {
      form.reset({ retentionYears: configQuery.data.retentionYears })
    }
  }, [configQuery.data, form])

  if (!isAdmin) {
    return (
      <p className="text-muted-foreground text-sm" role="status">
        {t('auditRetention.adminOnly')}
      </p>
    )
  }

  const onSubmit = form.handleSubmit((values) => {
    updateMutation.mutate(values, {
      onSuccess: () => {
        toast({ title: t('auditRetention.saved') })
      },
      onError: (error) => {
        toast({
          variant: 'destructive',
          title: resolveApiErrorMessage(error),
        })
      },
    })
  })

  const confirmPurge = () => {
    if (!purgeMode) return
    const dryRun = purgeMode === 'dryRun'
    purgeMutation.mutate(
      { dryRun },
      {
        onSuccess: (response) => {
          const result = response.data.data
          toast({
            title: dryRun
              ? t('auditRetention.dryRunSuccess', { count: result.candidatesCount })
              : t('auditRetention.purgeSuccess', { count: result.deletedCount }),
          })
          setPurgeMode(null)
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

  const runs = runsQuery.data?.content ?? []

  return (
    <div className="space-y-4">
      <p className="text-muted-foreground text-sm">{t('auditRetention.appendOnlyHint')}</p>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('auditRetention.configTitle')}</CardTitle>
        </CardHeader>
        <CardContent>
          {configQuery.isLoading ? (
            <p className="text-muted-foreground text-sm">{t('auditRetention.loading')}</p>
          ) : (
            <form onSubmit={onSubmit} className="flex max-w-md flex-col gap-3 sm:flex-row sm:items-end">
              <div className="flex-1 space-y-1">
                <Label htmlFor="retention-years">{t('auditRetention.fields.retentionYears')}</Label>
                <Input
                  id="retention-years"
                  type="number"
                  min={1}
                  max={30}
                  {...form.register('retentionYears')}
                />
                {form.formState.errors.retentionYears && (
                  <p className="text-danger text-sm" role="alert">
                    {t('auditRetention.invalidYears')}
                  </p>
                )}
              </div>
              <Button type="submit" className="w-fit bg-primary" disabled={updateMutation.isPending}>
                {t('actions.save')}
              </Button>
            </form>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('auditRetention.purgeTitle')}</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-2">
          <Button
            type="button"
            variant="outline"
            disabled={purgeMutation.isPending}
            onClick={() => setPurgeMode('dryRun')}
          >
            {t('auditRetention.dryRun')}
          </Button>
          <Button
            type="button"
            variant="destructive"
            disabled={purgeMutation.isPending}
            onClick={() => setPurgeMode('purge')}
          >
            {t('auditRetention.purge')}
          </Button>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('auditRetention.runsTitle')}</CardTitle>
        </CardHeader>
        <CardContent className="space-y-2 text-sm">
          {runsQuery.isLoading && (
            <p className="text-muted-foreground">{t('auditRetention.loading')}</p>
          )}
          {!runsQuery.isLoading && runs.length === 0 && (
            <p className="text-muted-foreground">{t('auditRetention.emptyRuns')}</p>
          )}
          {runs.map((run) => (
            <div key={run.id} className="rounded-md border border-border p-3">
              <p className="font-medium">
                {run.dryRun ? t('auditRetention.runDryRun') : t('auditRetention.runPurge')} ·{' '}
                {t(`auditRetention.triggeredBy.${run.triggeredBy}`)}
              </p>
              <p className="text-muted-foreground text-xs">
                {run.startedAt}
                {run.finishedAt ? ` → ${run.finishedAt}` : ''} · {run.candidatesCount}{' '}
                {t('auditRetention.candidatesCount')}
                {!run.dryRun
                  ? ` · ${run.deletedCount} ${t('auditRetention.deletedCount')}`
                  : ''}
              </p>
            </div>
          ))}
        </CardContent>
      </Card>

      <Dialog open={purgeMode != null} onOpenChange={(open) => !open && setPurgeMode(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {purgeMode === 'dryRun'
                ? t('auditRetention.confirmDryRunTitle')
                : t('auditRetention.confirmPurgeTitle')}
            </DialogTitle>
            <DialogDescription>
              {purgeMode === 'dryRun'
                ? t('auditRetention.confirmDryRunBody')
                : t('auditRetention.confirmPurgeBody')}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => setPurgeMode(null)}
              disabled={purgeMutation.isPending}
            >
              {t('actions.cancel')}
            </Button>
            <Button
              type="button"
              variant={purgeMode === 'purge' ? 'destructive' : 'default'}
              onClick={confirmPurge}
              disabled={purgeMutation.isPending}
            >
              {purgeMutation.isPending
                ? t('auditRetention.pending')
                : purgeMode === 'dryRun'
                  ? t('auditRetention.dryRun')
                  : t('auditRetention.purge')}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}

export default AuditRetentionPanel

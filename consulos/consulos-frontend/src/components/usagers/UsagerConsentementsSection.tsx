import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { z } from 'zod'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { toast } from '@/hooks/use-toast'
import {
  useCreateUsagerConsentement,
  useUsagerConsentements,
} from '@/hooks/useConsentements'
import { resolveApiErrorMessage } from '@/lib/apiErrors'
import { useAuthStore } from '@/stores/authStore'
import {
  CANAUX_CONSENTEMENT,
  DECISIONS_CONSENTEMENT,
  TYPES_CONSENTEMENT,
} from '@/types/consentement'
import {
  canViewUsagerConsentements,
  canWriteUsagerConsentements,
} from '@/utils/rolePermissions'

const consentementFormSchema = z.object({
  typeConsentement: z.enum([
    'TRAITEMENT_DONNEES_PERSONNELLES',
    'CONSERVATION_PIECES',
    'CONTACT_EMAIL_SMS',
  ]),
  decision: z.enum(['ACCORD', 'REVOCATION']),
  consentementAt: z.string().optional(),
  canal: z.enum(['GUICHET', 'TELEPHONE', 'EMAIL', 'PORTAIL']).optional(),
  commentaire: z.string().max(1000).optional(),
})

type ConsentementFormValues = z.infer<typeof consentementFormSchema>

export { consentementFormSchema }

interface UsagerConsentementsSectionProps {
  usagerId: string
  readOnly?: boolean
}

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString()
}

export function UsagerConsentementsSection({
  usagerId,
  readOnly = false,
}: UsagerConsentementsSectionProps) {
  const { t } = useTranslation('usagers')
  const userRole = useAuthStore((state) => state.user?.role)
  const canView = canViewUsagerConsentements(userRole)
  const canWrite = canWriteUsagerConsentements(userRole) && !readOnly

  const listQuery = useUsagerConsentements(usagerId, canView)
  const createMutation = useCreateUsagerConsentement(usagerId)

  const form = useForm<ConsentementFormValues>({
    resolver: zodResolver(consentementFormSchema),
    defaultValues: {
      typeConsentement: 'TRAITEMENT_DONNEES_PERSONNELLES',
      decision: 'ACCORD',
      consentementAt: '',
      canal: undefined,
      commentaire: '',
    },
  })

  if (!canView) {
    return null
  }

  const onSubmit = form.handleSubmit((values) => {
    createMutation.mutate(
      {
        typeConsentement: values.typeConsentement,
        decision: values.decision,
        consentementAt: values.consentementAt?.trim()
          ? new Date(values.consentementAt).toISOString()
          : undefined,
        canal: values.canal,
        commentaire: values.commentaire?.trim() || undefined,
      },
      {
        onSuccess: () => {
          toast({ title: t('consentements.success') })
          form.reset({
            typeConsentement: 'TRAITEMENT_DONNEES_PERSONNELLES',
            decision: 'ACCORD',
            consentementAt: '',
            canal: undefined,
            commentaire: '',
          })
        },
        onError: (error) => {
          toast({
            variant: 'destructive',
            title: resolveApiErrorMessage(error),
          })
        },
      },
    )
  })

  const items = listQuery.data ?? []

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader>
          <CardTitle>{t('consentements.historyTitle')}</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          {listQuery.isLoading && (
            <p className="text-muted-foreground text-sm">{t('loading')}</p>
          )}
          {!listQuery.isLoading && items.length === 0 && (
            <p className="text-muted-foreground text-sm">{t('consentements.empty')}</p>
          )}
          {items.map((item) => (
            <div
              key={item.id}
              className="flex flex-col gap-2 rounded-md border border-border p-3 sm:flex-row sm:items-start sm:justify-between"
            >
              <div className="space-y-1">
                <p className="text-sm font-medium">
                  {t(`consentements.types.${item.typeConsentement}`)}
                </p>
                <p className="text-muted-foreground text-xs">
                  {formatDateTime(item.consentementAt)}
                  {item.canal
                    ? ` · ${t(`consentements.canaux.${item.canal}`)}`
                    : ''}
                </p>
                {item.commentaire && (
                  <p className="text-sm">{item.commentaire}</p>
                )}
              </div>
              <Badge variant={item.decision === 'ACCORD' ? 'default' : 'destructive'}>
                {t(`consentements.decisions.${item.decision}`)}
              </Badge>
            </div>
          ))}
        </CardContent>
      </Card>

      {readOnly && (
        <p className="text-muted-foreground text-sm" role="status">
          {t('consentements.readOnlyAnonymised')}
        </p>
      )}

      {canWrite && (
        <Card>
          <CardHeader>
            <CardTitle>{t('consentements.formTitle')}</CardTitle>
          </CardHeader>
          <CardContent>
            <form onSubmit={onSubmit} className="grid max-w-xl gap-4">
              <div className="space-y-2">
                <Label htmlFor="consentement-type">{t('consentements.fields.type')}</Label>
                <Select
                  value={form.watch('typeConsentement')}
                  onValueChange={(value) =>
                    form.setValue(
                      'typeConsentement',
                      value as ConsentementFormValues['typeConsentement'],
                      { shouldValidate: true },
                    )
                  }
                >
                  <SelectTrigger id="consentement-type">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {TYPES_CONSENTEMENT.map((type) => (
                      <SelectItem key={type} value={type}>
                        {t(`consentements.types.${type}`)}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="space-y-2">
                <Label htmlFor="consentement-decision">
                  {t('consentements.fields.decision')}
                </Label>
                <Select
                  value={form.watch('decision')}
                  onValueChange={(value) =>
                    form.setValue(
                      'decision',
                      value as ConsentementFormValues['decision'],
                      { shouldValidate: true },
                    )
                  }
                >
                  <SelectTrigger id="consentement-decision">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {DECISIONS_CONSENTEMENT.map((decision) => (
                      <SelectItem key={decision} value={decision}>
                        {t(`consentements.decisions.${decision}`)}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="space-y-2">
                <Label htmlFor="consentement-at">{t('consentements.fields.consentementAt')}</Label>
                <Input
                  id="consentement-at"
                  type="datetime-local"
                  {...form.register('consentementAt')}
                />
              </div>

              <div className="space-y-2">
                <Label htmlFor="consentement-canal">{t('consentements.fields.canal')}</Label>
                <Select
                  value={form.watch('canal') ?? ''}
                  onValueChange={(value) =>
                    form.setValue(
                      'canal',
                      value as ConsentementFormValues['canal'],
                      { shouldValidate: true },
                    )
                  }
                >
                  <SelectTrigger id="consentement-canal">
                    <SelectValue placeholder={t('consentements.fields.canalOptional')} />
                  </SelectTrigger>
                  <SelectContent>
                    {CANAUX_CONSENTEMENT.map((canal) => (
                      <SelectItem key={canal} value={canal}>
                        {t(`consentements.canaux.${canal}`)}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="space-y-2">
                <Label htmlFor="consentement-commentaire">
                  {t('consentements.fields.commentaire')}
                </Label>
                <textarea
                  id="consentement-commentaire"
                  className="min-h-[80px] w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
                  {...form.register('commentaire')}
                />
              </div>

              <Button
                type="submit"
                className="w-fit bg-primary"
                disabled={createMutation.isPending}
              >
                {createMutation.isPending
                  ? t('consentements.submitting')
                  : t('consentements.submit')}
              </Button>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  )
}

export default UsagerConsentementsSection

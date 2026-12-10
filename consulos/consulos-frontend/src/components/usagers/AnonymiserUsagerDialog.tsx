import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { z } from 'zod'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { toast } from '@/hooks/use-toast'
import { useAnonymiserUsager } from '@/hooks/useUsagers'
import { resolveApiErrorMessage } from '@/lib/apiErrors'

const anonymiserMotifSchema = z.object({
  motif: z.string().trim().min(10).max(500),
})

type AnonymiserMotifForm = z.infer<typeof anonymiserMotifSchema>

export { anonymiserMotifSchema }

interface AnonymiserUsagerDialogProps {
  usagerId: string
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function AnonymiserUsagerDialog({
  usagerId,
  open,
  onOpenChange,
}: AnonymiserUsagerDialogProps) {
  const { t } = useTranslation('usagers')
  const anonymiser = useAnonymiserUsager(usagerId)

  const form = useForm<AnonymiserMotifForm>({
    resolver: zodResolver(anonymiserMotifSchema),
    defaultValues: { motif: '' },
    mode: 'onSubmit',
  })

  useEffect(() => {
    if (!open) {
      form.reset({ motif: '' })
    }
  }, [open, form])

  const onSubmit = form.handleSubmit((values) => {
    anonymiser.mutate(values.motif, {
      onSuccess: () => {
        toast({ title: t('anonymisation.success') })
        onOpenChange(false)
      },
      onError: (error) => {
        toast({
          variant: 'destructive',
          title: resolveApiErrorMessage(error),
        })
      },
    })
  })

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-lg">
        <DialogHeader>
          <DialogTitle>{t('anonymisation.confirmTitle')}</DialogTitle>
          <DialogDescription>{t('anonymisation.confirmBody')}</DialogDescription>
        </DialogHeader>

        <form onSubmit={onSubmit} className="space-y-4">
          <div className="space-y-2">
            <Label htmlFor="anonymiser-motif">{t('anonymisation.motifLabel')}</Label>
            <textarea
              id="anonymiser-motif"
              className="min-h-[100px] w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
              placeholder={t('anonymisation.motifHint')}
              disabled={anonymiser.isPending}
              aria-invalid={Boolean(form.formState.errors.motif)}
              {...form.register('motif')}
            />
            <p className="text-muted-foreground text-xs">{t('anonymisation.motifHint')}</p>
            {form.formState.errors.motif && (
              <p className="text-danger text-sm" role="alert">
                {t('anonymisation.motifInvalid')}
              </p>
            )}
          </div>

          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => onOpenChange(false)}
              disabled={anonymiser.isPending}
            >
              {t('anonymisation.cancel')}
            </Button>
            <Button type="submit" variant="destructive" disabled={anonymiser.isPending}>
              {anonymiser.isPending
                ? t('actions.anonymiserRgpdPending')
                : t('actions.anonymiserRgpd')}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}

export default AnonymiserUsagerDialog

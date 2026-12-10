import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { useCreateFileTicket } from '@/hooks/useFileAttente'
import { useToast } from '@/hooks/use-toast'
import {
  FILE_PRIORITE_DEFAULT,
  FILE_PRIORITE_PRESETS,
  fileTicketCreateSchema,
  toFileTicketCreateRequest,
  type FileTicketCreateFormValues,
} from '@/types/fileAttente'

interface CreateFileTicketDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
}

const emptyDefaults: FileTicketCreateFormValues = {
  typeService: '',
  motif: '',
  priorite: FILE_PRIORITE_DEFAULT,
  nomAffiche: '',
  guichetCible: '',
}

export function CreateFileTicketDialog({ open, onOpenChange }: CreateFileTicketDialogProps) {
  const { t } = useTranslation('accueil')
  const { toast } = useToast()
  const createMutation = useCreateFileTicket()

  const form = useForm<FileTicketCreateFormValues>({
    resolver: zodResolver(fileTicketCreateSchema),
    defaultValues: emptyDefaults,
  })

  const onSubmit = (values: FileTicketCreateFormValues) => {
    const payload = toFileTicketCreateRequest(values)

    createMutation.mutate(payload, {
      onSuccess: () => {
        toast({ title: t('create.success') })
        form.reset(emptyDefaults)
        onOpenChange(false)
      },
    })
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{t('create.title')}</DialogTitle>
        </DialogHeader>
        <Form {...form}>
          <form noValidate onSubmit={form.handleSubmit(onSubmit)} className="space-y-4">
            <FormField
              control={form.control}
              name="typeService"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>{t('create.typeService')}</FormLabel>
                  <FormControl>
                    <Input
                      {...field}
                      value={field.value ?? ''}
                      data-testid="file-ticket-type-service"
                    />
                  </FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            <FormField
              control={form.control}
              name="nomAffiche"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>{t('create.nomAffiche')}</FormLabel>
                  <FormControl>
                    <Input {...field} value={field.value ?? ''} />
                  </FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <FormField
                control={form.control}
                name="priorite"
                render={({ field }) => (
                  <FormItem>
                    <FormLabel>{t('create.priorite')}</FormLabel>
                    <Select
                      value={String(field.value ?? FILE_PRIORITE_DEFAULT)}
                      onValueChange={(value) => field.onChange(Number(value))}
                    >
                      <FormControl>
                        <SelectTrigger data-testid="file-ticket-priorite">
                          <SelectValue />
                        </SelectTrigger>
                      </FormControl>
                      <SelectContent>
                        {FILE_PRIORITE_PRESETS.map((p) => (
                          <SelectItem key={p.value} value={String(p.value)}>
                            {p.value} — {t(`priorites.${p.niveau}`)}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    <FormMessage />
                  </FormItem>
                )}
              />
              <FormField
                control={form.control}
                name="guichetCible"
                render={({ field }) => (
                  <FormItem>
                    <FormLabel>{t('create.guichetCible')}</FormLabel>
                    <FormControl>
                      <Input {...field} value={field.value ?? ''} />
                    </FormControl>
                    <FormMessage />
                  </FormItem>
                )}
              />
            </div>
            <FormField
              control={form.control}
              name="usagerId"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>{t('create.usagerId')}</FormLabel>
                  <FormControl>
                    <Input {...field} value={field.value ?? ''} />
                  </FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            <FormField
              control={form.control}
              name="rdvId"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>{t('create.rdvId')}</FormLabel>
                  <FormControl>
                    <Input {...field} value={field.value ?? ''} />
                  </FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            <DialogFooter className="gap-2 sm:gap-0">
              <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
                {t('create.cancel')}
              </Button>
              <Button type="submit" disabled={createMutation.isPending} data-testid="file-ticket-submit">
                {t('create.submit')}
              </Button>
            </DialogFooter>
          </form>
        </Form>
      </DialogContent>
    </Dialog>
  )
}

export default CreateFileTicketDialog

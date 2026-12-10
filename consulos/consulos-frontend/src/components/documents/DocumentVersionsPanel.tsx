import { Download, RotateCcw } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { toast } from '@/hooks/use-toast'
import {
  useDocumentVersions,
  useDownloadDocumentVersion,
  useRestoreDocumentVersion,
} from '@/hooks/useDocuments'
import { resolveApiErrorMessage } from '@/lib/apiErrors'
import { useAuthStore } from '@/stores/authStore'
import { formatFileSize } from '@/utils/documentStatus'
import {
  canDownloadDocumentVersion,
  canListDocumentVersions,
  canRestoreDocumentVersion,
} from '@/utils/rolePermissions'

interface DocumentVersionsPanelProps {
  documentId: string
  enabled?: boolean
  onRestored?: () => void
}

export function DocumentVersionsPanel({
  documentId,
  enabled = true,
  onRestored,
}: DocumentVersionsPanelProps) {
  const { t } = useTranslation('documents')
  const role = useAuthStore((state) => state.user?.role)
  const canList = canListDocumentVersions(role)
  const canDownload = canDownloadDocumentVersion(role)
  const canRestore = canRestoreDocumentVersion(role)

  const versionsQuery = useDocumentVersions(documentId, enabled && canList)
  const downloadMutation = useDownloadDocumentVersion()
  const restoreMutation = useRestoreDocumentVersion()

  if (!canList) {
    return null
  }

  const handleDownload = (versionNumber: number) => {
    downloadMutation.mutate(
      { documentId, versionNumber },
      {
        onSuccess: (data) => {
          const anchor = document.createElement('a')
          anchor.href = data.url
          anchor.rel = 'noopener'
          anchor.target = '_blank'
          document.body.appendChild(anchor)
          anchor.click()
          anchor.remove()
        },
        onError: (error) => {
          toast({
            variant: 'destructive',
            title: resolveApiErrorMessage(error) || t('versions.error.download'),
          })
        },
      },
    )
  }

  const handleRestore = (versionNumber: number) => {
    if (!window.confirm(t('versions.restoreConfirm', { version: versionNumber }))) {
      return
    }
    restoreMutation.mutate(
      { documentId, versionNumber },
      {
        onSuccess: () => {
          toast({ title: t('versions.restored') })
          onRestored?.()
        },
        onError: (error) => {
          toast({
            variant: 'destructive',
            title: resolveApiErrorMessage(error) || t('versions.error.restore'),
          })
        },
      },
    )
  }

  return (
    <div className="mt-4 rounded-md border bg-surface p-3">
      <p className="mb-2 text-sm font-medium text-primary">{t('versions.title')}</p>
      {versionsQuery.isLoading && (
        <p className="text-muted-foreground text-xs">{t('loading')}</p>
      )}
      {versionsQuery.isError && (
        <p className="text-danger text-xs">{t('versions.error.list')}</p>
      )}
      {versionsQuery.data && versionsQuery.data.length === 0 && (
        <p className="text-muted-foreground text-xs">{t('versions.empty')}</p>
      )}
      {versionsQuery.data && versionsQuery.data.length > 0 && (
        <ul className="space-y-2">
          {versionsQuery.data.map((version) => (
            <li
              key={version.versionNumber}
              className="flex flex-col gap-2 rounded border bg-white p-2 sm:flex-row sm:items-center sm:justify-between"
            >
              <div className="min-w-0 space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="text-sm font-medium">
                    {t('versions.versionLabel', { version: version.versionNumber })}
                  </span>
                  {version.isCurrent && (
                    <Badge variant="outline" className="text-xs">
                      {t('versions.current')}
                    </Badge>
                  )}
                </div>
                <p className="text-muted-foreground truncate text-xs">{version.nomOriginal}</p>
                <p className="text-muted-foreground text-xs">
                  {new Date(version.createdAt).toLocaleString()} ·{' '}
                  {formatFileSize(version.tailleOctets ?? null)}
                </p>
              </div>
              <div className="flex flex-wrap gap-1">
                {canDownload && (
                  <Button
                    type="button"
                    size="sm"
                    variant="outline"
                    disabled={downloadMutation.isPending}
                    onClick={() => handleDownload(version.versionNumber)}
                  >
                    <Download className="mr-1 h-3.5 w-3.5" />
                    {t('versions.download')}
                  </Button>
                )}
                {canRestore && !version.isCurrent && (
                  <Button
                    type="button"
                    size="sm"
                    variant="outline"
                    disabled={restoreMutation.isPending}
                    onClick={() => handleRestore(version.versionNumber)}
                  >
                    <RotateCcw className="mr-1 h-3.5 w-3.5" />
                    {t('versions.restore')}
                  </Button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

export default DocumentVersionsPanel

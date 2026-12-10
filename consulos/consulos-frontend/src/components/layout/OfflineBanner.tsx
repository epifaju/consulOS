import { WifiOff } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useOnlineStatus } from '@/hooks/useOnlineStatus'

export function OfflineBanner() {
  const { t } = useTranslation('common')
  const online = useOnlineStatus()

  if (online) {
    return null
  }

  return (
    <div
      role="status"
      data-testid="offline-banner"
      className="flex items-start gap-3 border-b border-warning/40 bg-warning/10 px-4 py-3 text-sm text-warning md:px-6"
    >
      <WifiOff className="mt-0.5 h-4 w-4 shrink-0" aria-hidden />
      <div>
        <p className="font-medium">{t('offline.title')}</p>
        <p className="text-warning/90">{t('offline.description')}</p>
      </div>
    </div>
  )
}

export default OfflineBanner

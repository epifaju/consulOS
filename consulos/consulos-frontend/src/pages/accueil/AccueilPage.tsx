import { Link } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { ListOrdered } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

export function AccueilPage() {
  const { t } = useTranslation('accueil')

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary">{t('title')}</h1>
        <p className="text-muted-foreground mt-1 text-sm">{t('subtitle')}</p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-primary">
            <ListOrdered className="h-5 w-5" />
            {t('file.title')}
          </CardTitle>
          <CardDescription>{t('subtitle')}</CardDescription>
        </CardHeader>
        <CardContent>
          <Button asChild data-testid="accueil-open-file">
            <Link to="/accueil/file">{t('openFile')}</Link>
          </Button>
        </CardContent>
      </Card>
    </div>
  )
}

export default AccueilPage

import { Link } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { AlertTriangle } from 'lucide-react'
import { Button } from '@/components/ui/button'
import type { DoublonGroup, DoublonMotif } from '@/types/usager'

const KNOWN_MOTIFS: readonly DoublonMotif[] = [
  'EXACT_NOM_DATE_NATIONALITE',
  'NUMERO_DOCUMENT',
  'PHONETIQUE',
  'FUZZY',
]

interface DoublonAlertProps {
  doublons: DoublonGroup[]
  onIgnore: () => void
}

function formatScore(score: number | undefined): string | null {
  if (score == null || Number.isNaN(score)) {
    return null
  }
  return `${Math.round(score * 100)}%`
}

function isKnownMotif(motif: string): motif is DoublonMotif {
  return (KNOWN_MOTIFS as readonly string[]).includes(motif)
}

export function DoublonAlert({ doublons, onIgnore }: DoublonAlertProps) {
  const { t } = useTranslation('usagers')

  if (doublons.length === 0) {
    return null
  }

  return (
    <div className="rounded-md border border-warning/40 bg-warning/10 p-4" data-testid="doublon-alert">
      <div className="flex items-start gap-3">
        <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-warning" />
        <div className="flex-1 space-y-2">
          <p className="text-sm font-medium text-warning">{t('doublon.title')}</p>
          {doublons.map((group, index) => {
            const motifLabel = isKnownMotif(group.motif)
              ? t(`doublon.motifs.${group.motif}`)
              : group.motif
            const groupScore = formatScore(group.score)
            return (
              <div key={`${group.motif}-${index}`} className="space-y-1">
                <p className="text-muted-foreground text-xs">
                  {motifLabel}
                  {groupScore != null && (
                    <span className="ml-2 font-medium text-warning">
                      {t('doublon.score', { score: groupScore })}
                    </span>
                  )}
                </p>
                <ul className="space-y-1">
                  {group.similaires.map((usager) => {
                    const itemScore = formatScore(usager.score)
                    return (
                      <li key={usager.id} className="flex flex-wrap items-center gap-2">
                        <Link
                          to={`/usagers/${usager.id}`}
                          className="text-primary text-sm underline hover:text-accent"
                        >
                          {usager.numero} — {usager.prenom} {usager.nom}
                        </Link>
                        {itemScore != null && (
                          <span className="text-muted-foreground text-xs">
                            {t('doublon.score', { score: itemScore })}
                          </span>
                        )}
                      </li>
                    )
                  })}
                </ul>
              </div>
            )
          })}
          <Button type="button" variant="outline" size="sm" onClick={onIgnore}>
            {t('doublon.ignore')}
          </Button>
        </div>
      </div>
    </div>
  )
}

export default DoublonAlert

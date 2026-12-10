import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Sparkles } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  useAiCommentSuggestion,
  useAiDraftHelp,
  useAiStatus,
  useAiSummary,
} from '@/hooks/useAiAssist'
import { useAddDossierCommentaire } from '@/hooks/useDossiers'
import { toast } from '@/hooks/use-toast'
import { resolveApiErrorMessage } from '@/lib/apiErrors'
import { getApiErrorCode, isFeatureUnavailable } from '@/lib/featureAvailability'
import { useAuthStore } from '@/stores/authStore'
import type { AiAssist, AiLocale } from '@/types/ai'
import { canUseAiAssist, canViewAiStatus } from '@/utils/rolePermissions'

interface AiAssistPanelProps {
  dossierId: string
}

function resolveAiLocale(language: string): AiLocale {
  if (language.startsWith('en')) return 'en'
  if (language.startsWith('pt')) return 'pt'
  return 'fr'
}

function resolveAiErrorMessage(error: unknown, t: (key: string) => string): string {
  const code = getApiErrorCode(error)
  if (code === 'AI_DISABLED' || isFeatureUnavailable(error)) {
    return t('errors.disabled')
  }
  if (code === 'AI_EXTERNAL_BLOCKED') {
    return t('errors.externalBlocked')
  }
  if (code === 'AI_DECISION_FORBIDDEN') {
    return t('errors.decisionForbidden')
  }
  if (code === 'AI_PROVIDER_ERROR') {
    return t('errors.providerError')
  }
  return resolveApiErrorMessage(error) || t('errors.generic')
}

export function AiAssistPanel({ dossierId }: AiAssistPanelProps) {
  const { t, i18n } = useTranslation('ai')
  const role = useAuthStore((s) => s.user?.role)
  const canUse = canUseAiAssist(role)
  const canViewStatus = canViewAiStatus(role)

  const [intent, setIntent] = useState('')
  const [draft, setDraft] = useState('')
  const [instruction, setInstruction] = useState('')
  const [result, setResult] = useState<AiAssist | null>(null)
  const [lastError, setLastError] = useState<string | null>(null)
  const [featureUnavailable, setFeatureUnavailable] = useState(false)

  const statusQuery = useAiStatus(canViewStatus)
  const summaryMutation = useAiSummary(dossierId)
  const commentMutation = useAiCommentSuggestion(dossierId)
  const draftMutation = useAiDraftHelp(dossierId)
  const insertMutation = useAddDossierCommentaire(dossierId)

  if (!canUse) {
    return null
  }

  const locale = resolveAiLocale(i18n.language)
  const pending =
    summaryMutation.isPending ||
    commentMutation.isPending ||
    draftMutation.isPending ||
    insertMutation.isPending

  const status = statusQuery.data
  const unavailable =
    featureUnavailable ||
    (canViewStatus && statusQuery.isSuccess && statusQuery.data === null) ||
    (status != null && !status.enabled)

  const handleAssistError = (error: unknown) => {
    if (isFeatureUnavailable(error)) {
      setFeatureUnavailable(true)
    }
    setLastError(resolveAiErrorMessage(error, t))
    setResult(null)
  }

  const runSummary = () => {
    setLastError(null)
    summaryMutation.mutate(
      { locale },
      {
        onSuccess: (data) => setResult(data),
        onError: handleAssistError,
      },
    )
  }

  const runCommentSuggestion = () => {
    setLastError(null)
    commentMutation.mutate(
      { locale, intent: intent.trim() || undefined },
      {
        onSuccess: (data) => setResult(data),
        onError: handleAssistError,
      },
    )
  }

  const runDraftHelp = () => {
    if (!draft.trim()) return
    setLastError(null)
    draftMutation.mutate(
      {
        draft: draft.trim(),
        instruction: instruction.trim() || undefined,
        locale,
      },
      {
        onSuccess: (data) => setResult(data),
        onError: handleAssistError,
      },
    )
  }

  const handleInsert = () => {
    if (!result?.text.trim()) return
    insertMutation.mutate(result.text.trim(), {
      onSuccess: () => {
        toast({ title: t('result.inserted') })
      },
      onError: (error) => {
        setLastError(resolveApiErrorMessage(error) || t('errors.insertFailed'))
      },
    })
  }

  return (
    <Card data-testid="ai-assist-panel">
      <CardHeader className="pb-3">
        <CardTitle className="flex items-center gap-2 text-base text-primary">
          <Sparkles className="h-4 w-4" />
          {t('title')}
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        <p className="rounded-md border border-accent/30 bg-light/40 px-3 py-2 text-sm text-primary">
          {t('disclaimer.assistiveOnly')}
        </p>

        {canViewStatus && (
          <div className="space-y-1 text-sm" data-testid="ai-status">
            <p className="text-muted-foreground text-xs">{t('status.label')}</p>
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
              </div>
            )}
          </div>
        )}

        {unavailable && (
          <p className="text-muted-foreground text-sm" data-testid="ai-unavailable">
            {t('status.unavailable')}
          </p>
        )}

        <div className="flex flex-col gap-2 sm:flex-row sm:flex-wrap">
          <Button
            type="button"
            size="sm"
            variant="outline"
            disabled={unavailable || pending}
            onClick={runSummary}
            data-testid="ai-summary"
          >
            {summaryMutation.isPending ? t('actions.pending') : t('actions.summary')}
          </Button>
          <Button
            type="button"
            size="sm"
            variant="outline"
            disabled={unavailable || pending}
            onClick={runCommentSuggestion}
            data-testid="ai-comment-suggestion"
          >
            {commentMutation.isPending
              ? t('actions.pending')
              : t('actions.commentSuggestion')}
          </Button>
        </div>

        <div className="space-y-2">
          <Label htmlFor="ai-intent">{t('fields.intent')}</Label>
          <Input
            id="ai-intent"
            value={intent}
            onChange={(e) => setIntent(e.target.value)}
            placeholder={t('fields.intentPlaceholder')}
            disabled={unavailable || pending}
          />
        </div>

        <div className="space-y-2">
          <Label htmlFor="ai-draft">{t('fields.draft')}</Label>
          <textarea
            id="ai-draft"
            className="min-h-[80px] w-full rounded-md border px-3 py-2 text-sm"
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            placeholder={t('fields.draftPlaceholder')}
            disabled={unavailable || pending}
          />
          <Label htmlFor="ai-instruction">{t('fields.instruction')}</Label>
          <Input
            id="ai-instruction"
            value={instruction}
            onChange={(e) => setInstruction(e.target.value)}
            placeholder={t('fields.instructionPlaceholder')}
            disabled={unavailable || pending}
          />
          <Button
            type="button"
            size="sm"
            variant="outline"
            disabled={unavailable || pending || !draft.trim()}
            onClick={runDraftHelp}
            data-testid="ai-draft-help"
          >
            {draftMutation.isPending ? t('actions.pending') : t('actions.draftHelp')}
          </Button>
        </div>

        {lastError && (
          <p className="text-danger text-sm" data-testid="ai-error">
            {lastError}
          </p>
        )}

        <div className="space-y-2 rounded-md border bg-background px-3 py-2">
          <p className="whitespace-pre-wrap text-sm" data-testid="ai-result">
            {result?.text || t('result.empty')}
          </p>
          {result?.disclaimer && (
            <p className="text-muted-foreground text-xs">{result.disclaimer}</p>
          )}
          <Button
            type="button"
            size="sm"
            disabled={!result?.text.trim() || insertMutation.isPending}
            onClick={handleInsert}
            data-testid="ai-insert"
          >
            {t('actions.insert')}
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}

export default AiAssistPanel

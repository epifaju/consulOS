export type TypeConsentement =
  | 'TRAITEMENT_DONNEES_PERSONNELLES'
  | 'CONSERVATION_PIECES'
  | 'CONTACT_EMAIL_SMS'

export type DecisionConsentement = 'ACCORD' | 'REVOCATION'

export type CanalConsentement = 'GUICHET' | 'TELEPHONE' | 'EMAIL' | 'PORTAIL'

export const TYPES_CONSENTEMENT: readonly TypeConsentement[] = [
  'TRAITEMENT_DONNEES_PERSONNELLES',
  'CONSERVATION_PIECES',
  'CONTACT_EMAIL_SMS',
] as const

export const DECISIONS_CONSENTEMENT: readonly DecisionConsentement[] = [
  'ACCORD',
  'REVOCATION',
] as const

export const CANAUX_CONSENTEMENT: readonly CanalConsentement[] = [
  'GUICHET',
  'TELEPHONE',
  'EMAIL',
  'PORTAIL',
] as const

export interface Consentement {
  id: string
  usagerId: string
  typeConsentement: TypeConsentement
  decision: DecisionConsentement
  consentementAt: string
  enregistreParUserId: string | null
  canal: CanalConsentement | null
  commentaire: string | null
  createdAt: string
}

export interface ConsentementCreateRequest {
  typeConsentement: TypeConsentement
  decision: DecisionConsentement
  consentementAt?: string
  canal?: CanalConsentement
  commentaire?: string
}

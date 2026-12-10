export type TypeDocumentConservation =
  | 'PASSEPORT'
  | 'CNI'
  | 'TITRE_SEJOUR'
  | 'ACTE_ETAT_CIVIL'
  | 'JUSTIFICATIF_DOMICILE'
  | 'AUTRE'

export const CONSERVATION_DOCUMENT_TYPES: readonly TypeDocumentConservation[] = [
  'PASSEPORT',
  'CNI',
  'TITRE_SEJOUR',
  'ACTE_ETAT_CIVIL',
  'JUSTIFICATIF_DOMICILE',
  'AUTRE',
] as const

export interface ConservationPolitique {
  typeDocument: TypeDocumentConservation | string
  dureeMois: number
  actif: boolean
  updatedAt?: string | null
}

export interface ConservationPolitiqueUpdateRequest {
  dureeMois: number
  actif: boolean
}

export interface ConservationEcheance {
  documentId: string
  usagerId: string | null
  dossierId: string | null
  typeDocument: string
  nomOriginal: string | null
  createdAt: string
  echeanceAt: string
  dureeMoisAppliquee: number | null
  politiqueActive: boolean
}

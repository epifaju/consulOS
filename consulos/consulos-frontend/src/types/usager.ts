import type { StatutControle } from '@/types/document'

export type TypeUsager = 'DIASPORA' | 'MANDATAIRE' | 'AUTRE'
export type TypeDocument = 'PASSEPORT' | 'CNI' | 'TITRE_SEJOUR' | 'AUTRE'

export interface UsagerSummary {
  id: string
  numero: string
  nom: string
  prenom: string
  nationalite: string | null
  typeUsager: TypeUsager
  telephone: string | null
  email: string | null
  actif: boolean
}

export interface UsagerDetail extends UsagerSummary {
  dateNaissance: string | null
  lieuNaissance: string | null
  adresse: string | null
  numeroDocument: string | null
  typeDocument: TypeDocument | null
  metadata: Record<string, unknown>
  organisationId: string
  createdAt: string
  updatedAt: string
  /** Présent si le backend enrichit le détail après anonymisation RGPD. */
  anonymiseAt?: string | null
  dejaAnonymise?: boolean
}

export interface UsagerAnonymiserRequest {
  motif: string
}

export interface UsagerAnonymisation {
  usagerId: string
  numero: string
  anonymiseAt: string | null
  anonymiseParUserId: string | null
  motif: string | null
  dejaAnonymise: boolean
}

export interface UsagerCreateRequest {
  nom: string
  prenom: string
  dateNaissance?: string
  lieuNaissance?: string
  nationalite?: string
  typeUsager?: TypeUsager
  telephone?: string
  email?: string
  adresse?: string
  numeroDocument?: string
  typeDocument?: TypeDocument
}

export interface UsagerUpdateRequest {
  nom?: string
  prenom?: string
  dateNaissance?: string
  lieuNaissance?: string
  nationalite?: string
  typeUsager?: TypeUsager
  telephone?: string
  email?: string
  adresse?: string
  numeroDocument?: string
  typeDocument?: TypeDocument
}

export type DoublonMotif =
  | 'EXACT_NOM_DATE_NATIONALITE'
  | 'NUMERO_DOCUMENT'
  | 'PHONETIQUE'
  | 'FUZZY'

export interface DoublonSimilaire extends UsagerSummary {
  score?: number
}

export interface DoublonGroup {
  similaires: DoublonSimilaire[]
  motif: DoublonMotif | string
  score?: number
  seuilApplique?: number
}

export interface UsagerCreateResponse {
  usager: UsagerDetail
  doublonsPotentiels: DoublonGroup[]
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  page: number
  size: number
  first: boolean
  last: boolean
}

export interface UsagerListParams {
  q?: string
  page?: number
  size?: number
  sort?: string
  typeUsager?: TypeUsager | ''
  nationalite?: string
}

export interface DoublonParams {
  nom: string
  dateNaissance: string
  nationalite: string
  prenom?: string
  numeroDocument?: string
  excludeId?: string
}

export interface UsagerLinkedDossier {
  id: string
  numero: string
  typeService: string | null
  statut: string | null
  createdAt: string | null
}

export interface UsagerDocumentSummary {
  id: string
  dossierId: string | null
  dossierReference: string | null
  nomOriginal: string
  typeDocument: string
  mimeType: string | null
  tailleOctets: number | null
  statutControle: StatutControle
  createdAt: string
}

export interface UsagerActivityItem {
  occurredAt: string
  category: 'DOSSIER' | 'RDV' | 'ENCAISSEMENT'
  title: string
  detail: string | null
  relatedId: string
}

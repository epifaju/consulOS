import { hasPermission, normalizeRole, RBAC_NAV, type NavPath } from '@/utils/rbacMatrix'

export type { NavPath }

export function canWriteUsagers(role: string | undefined): boolean {
  return hasPermission(role, 'usagers:write')
}

export function canDeleteUsagers(role: string | undefined): boolean {
  return hasPermission(role, 'usagers:delete')
}

export function canExportUsagerRgpd(role: string | undefined): boolean {
  return hasPermission(role, 'usagers:rgpd-export')
}

export function canExportUsagerFichePdf(role: string | undefined): boolean {
  return canExportUsagerRgpd(role)
}

/** POST /usagers/{id}/anonymiser — ADMIN uniquement. */
export function canAnonymiserUsager(role: string | undefined): boolean {
  return role === 'ROLE_ADMIN'
}

/** GET /usagers/{id}/anonymisation — ADMIN, SUPERVISEUR. */
export function canViewUsagerAnonymisation(role: string | undefined): boolean {
  return role === 'ROLE_ADMIN' || role === 'ROLE_SUPERVISEUR'
}

/** GET /usagers/{id}/consentements — ACCUEIL, AGENT, ADMIN, SUPERVISEUR. */
export function canViewUsagerConsentements(role: string | undefined): boolean {
  return (
    role === 'ROLE_ACCUEIL' ||
    role === 'ROLE_AGENT' ||
    role === 'ROLE_ADMIN' ||
    role === 'ROLE_SUPERVISEUR'
  )
}

/** POST /usagers/{id}/consentements — ACCUEIL, AGENT, ADMIN. */
export function canWriteUsagerConsentements(role: string | undefined): boolean {
  return role === 'ROLE_ACCUEIL' || role === 'ROLE_AGENT' || role === 'ROLE_ADMIN'
}

/** Conservation documentaire /audit retention — ADMIN. */
export function canManageOrganisationRetention(role: string | undefined): boolean {
  return role === 'ROLE_ADMIN'
}

/** GET /documents/{id}/versions — AGENT, SUPERVISEUR, ADMIN. */
export function canListDocumentVersions(role: string | undefined): boolean {
  const normalized = normalizeRole(role)
  return (
    normalized === 'ROLE_AGENT' ||
    normalized === 'ROLE_SUPERVISEUR' ||
    normalized === 'ROLE_ADMIN'
  )
}

/** GET /documents/{id}/versions/{n}/download-url — + CAISSIER. */
export function canDownloadDocumentVersion(role: string | undefined): boolean {
  return canListDocumentVersions(role) || normalizeRole(role) === 'ROLE_CAISSIER'
}

/** POST /documents/{id}/versions/{n}/restore — AGENT, SUPERVISEUR, ADMIN. */
export function canRestoreDocumentVersion(role: string | undefined): boolean {
  return canListDocumentVersions(role)
}

export function canAssignDossierAgent(role: string | undefined): boolean {
  return hasPermission(role, 'dossiers:assign')
}

export function canViewDashboardSupervision(role: string | undefined): boolean {
  return hasPermission(role, 'dashboard:read')
}

export function canViewDashboardRecettes(role: string | undefined): boolean {
  return hasPermission(role, 'dashboard:recettes')
}

export function canAccessReseau(role: string | undefined): boolean {
  return hasPermission(role, 'reseau:read')
}

/** GET /file-attente — ACCUEIL, AGENT, SUPERVISEUR, ADMIN. */
export function canViewFileAttente(role: string | undefined): boolean {
  return hasPermission(role, 'file:read')
}

/** POST /file-attente/tickets (+ annuler) — ACCUEIL, ADMIN. */
export function canCreateFileTicket(role: string | undefined): boolean {
  return hasPermission(role, 'file:write')
}

export function canCancelFileTicket(role: string | undefined): boolean {
  return canCreateFileTicket(role)
}

/** Transitions appeler / prendre / terminer / no-show — AGENT, ADMIN. */
export function canCallFileTicket(role: string | undefined): boolean {
  return hasPermission(role, 'file:call')
}

/** PATCH priorité — SUPERVISEUR, ADMIN. */
export function canPrioritizeFileTicket(role: string | undefined): boolean {
  return hasPermission(role, 'file:priorite')
}

export function canAccessNav(path: NavPath, role: string | undefined): boolean {
  if (role == null) {
    return false
  }
  return RBAC_NAV[path].includes(role)
}

export function canAccessAdministration(role: string | undefined): boolean {
  return canAccessNav('/administration', role)
}

/** Consultations / échanges partenaires — AGENT, SUPERVISEUR, ADMIN. */
export function canUsePartners(role: string | undefined): boolean {
  const normalized = normalizeRole(role)
  return (
    normalized === 'ROLE_AGENT' ||
    normalized === 'ROLE_SUPERVISEUR' ||
    normalized === 'ROLE_ADMIN'
  )
}

/** GET /partners/status — SUPERVISEUR, ADMIN. */
export function canViewPartnersStatus(role: string | undefined): boolean {
  const normalized = normalizeRole(role)
  return normalized === 'ROLE_SUPERVISEUR' || normalized === 'ROLE_ADMIN'
}

/** IA assistive dossier — AGENT, SUPERVISEUR, ADMIN. */
export function canUseAiAssist(role: string | undefined): boolean {
  return canUsePartners(role)
}

/** GET /ai/status — SUPERVISEUR, ADMIN. */
export function canViewAiStatus(role: string | undefined): boolean {
  return canViewPartnersStatus(role)
}

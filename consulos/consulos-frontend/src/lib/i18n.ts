import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import frCommon from '@/locales/fr/common.json'
import frAuth from '@/locales/fr/auth.json'
import frAccueil from '@/locales/fr/accueil.json'
import frUsagers from '@/locales/fr/usagers.json'
import frDossiers from '@/locales/fr/dossiers.json'
import frRendezvous from '@/locales/fr/rendezvous.json'
import frDocuments from '@/locales/fr/documents.json'
import frEncaissements from '@/locales/fr/encaissements.json'
import frDashboard from '@/locales/fr/dashboard.json'
import frAdmin from '@/locales/fr/admin.json'
import frPortal from '@/locales/fr/portal.json'
import frReporting from '@/locales/fr/reporting.json'
import frRegional from '@/locales/fr/regional.json'
import frPartners from '@/locales/fr/partners.json'
import frAi from '@/locales/fr/ai.json'
import enCommon from '@/locales/en/common.json'
import enAuth from '@/locales/en/auth.json'
import enAccueil from '@/locales/en/accueil.json'
import enUsagers from '@/locales/en/usagers.json'
import enDossiers from '@/locales/en/dossiers.json'
import enRendezvous from '@/locales/en/rendezvous.json'
import enDocuments from '@/locales/en/documents.json'
import enEncaissements from '@/locales/en/encaissements.json'
import enDashboard from '@/locales/en/dashboard.json'
import enAdmin from '@/locales/en/admin.json'
import enPortal from '@/locales/en/portal.json'
import enReporting from '@/locales/en/reporting.json'
import enRegional from '@/locales/en/regional.json'
import enPartners from '@/locales/en/partners.json'
import enAi from '@/locales/en/ai.json'
import ptCommon from '@/locales/pt/common.json'
import ptAuth from '@/locales/pt/auth.json'
import ptAccueil from '@/locales/pt/accueil.json'
import ptUsagers from '@/locales/pt/usagers.json'
import ptDossiers from '@/locales/pt/dossiers.json'
import ptRendezvous from '@/locales/pt/rendezvous.json'
import ptDocuments from '@/locales/pt/documents.json'
import ptEncaissements from '@/locales/pt/encaissements.json'
import ptDashboard from '@/locales/pt/dashboard.json'
import ptAdmin from '@/locales/pt/admin.json'
import ptPortal from '@/locales/pt/portal.json'
import ptReporting from '@/locales/pt/reporting.json'
import ptRegional from '@/locales/pt/regional.json'
import ptPartners from '@/locales/pt/partners.json'
import ptAi from '@/locales/pt/ai.json'

const namespaces = [
  'common',
  'auth',
  'accueil',
  'usagers',
  'dossiers',
  'rendezvous',
  'documents',
  'encaissements',
  'dashboard',
  'admin',
  'portal',
  'reporting',
  'regional',
  'partners',
  'ai',
] as const

function initialLanguage(): string {
  if (typeof localStorage === 'undefined') {
    return 'fr'
  }
  const stored = localStorage.getItem('consulos-lang')
  return stored === 'en' || stored === 'pt' || stored === 'fr' ? stored : 'fr'
}

void i18n.use(initReactI18next).init({
  lng: initialLanguage(),
  fallbackLng: 'fr',
  ns: namespaces,
  defaultNS: 'common',
  interpolation: {
    escapeValue: false,
  },
  resources: {
    fr: {
      common: frCommon,
      auth: frAuth,
      accueil: frAccueil,
      usagers: frUsagers,
      dossiers: frDossiers,
      rendezvous: frRendezvous,
      documents: frDocuments,
      encaissements: frEncaissements,
      dashboard: frDashboard,
      admin: frAdmin,
      portal: frPortal,
      reporting: frReporting,
      regional: frRegional,
      partners: frPartners,
      ai: frAi,
    },
    en: {
      common: enCommon,
      auth: enAuth,
      accueil: enAccueil,
      usagers: enUsagers,
      dossiers: enDossiers,
      rendezvous: enRendezvous,
      documents: enDocuments,
      encaissements: enEncaissements,
      dashboard: enDashboard,
      admin: enAdmin,
      portal: enPortal,
      reporting: enReporting,
      regional: enRegional,
      partners: enPartners,
      ai: enAi,
    },
    pt: {
      common: ptCommon,
      auth: ptAuth,
      accueil: ptAccueil,
      usagers: ptUsagers,
      dossiers: ptDossiers,
      rendezvous: ptRendezvous,
      documents: ptDocuments,
      encaissements: ptEncaissements,
      dashboard: ptDashboard,
      admin: ptAdmin,
      portal: ptPortal,
      reporting: ptReporting,
      regional: ptRegional,
      partners: ptPartners,
      ai: ptAi,
    },
  },
})

export default i18n

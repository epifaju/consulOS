import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import pg from 'pg'
import { DB, API_URL } from './helpers/env'
import { clearLoginRateLimit } from './helpers/rateLimit'

const HASH = '$2b$12$BXEkQ5aHPdeGaGSb.ScvtOUl5iwZ6iB1a45XZTHHPncr79VEG5Yxm'

const E2E_USERS: Array<{ email: string; nom: string; prenom: string; role: string; org: string; actif: boolean }> = [
  { email: 'accueil@consulos.local', nom: 'Accueil', prenom: 'Test', role: 'ROLE_ACCUEIL', org: 'GNB-FR', actif: true },
  { email: 'inactive@consulos.local', nom: 'Inactif', prenom: 'Test', role: 'ROLE_AGENT', org: 'GNB-FR', actif: false },
  { email: 'admin@sen.consulos.local', nom: 'Admin', prenom: 'Senegal', role: 'ROLE_ADMIN', org: 'SEN-FR', actif: true },
  { email: 'agent@sen.consulos.local', nom: 'Agent', prenom: 'Senegal', role: 'ROLE_AGENT', org: 'SEN-FR', actif: true },
  { email: 'superviseur@sen.consulos.local', nom: 'Superviseur', prenom: 'Senegal', role: 'ROLE_SUPERVISEUR', org: 'SEN-FR', actif: true },
  { email: 'caissier@sen.consulos.local', nom: 'Caissier', prenom: 'Senegal', role: 'ROLE_CAISSIER', org: 'SEN-FR', actif: true },
  { email: 'accueil@sen.consulos.local', nom: 'Accueil', prenom: 'Senegal', role: 'ROLE_ACCUEIL', org: 'SEN-FR', actif: true },
]

function writeTestFiles(): void {
  const dir = path.join(path.dirname(fileURLToPath(import.meta.url)), 'test-files')
  fs.mkdirSync(dir, { recursive: true })
  const pdf = `%PDF-1.4
1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj
2 0 obj<</Type/Pages/Count 1/Kids[3 0 R]>>endobj
3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 300 144]/Contents 4 0 R>>endobj
4 0 obj<</Length 68>>stream
BT /F1 18 Tf 40 80 Td (ConsulOS recu test) Tj ET
endstream
endobj
trailer<</Root 1 0 R>>
%%EOF
`
  fs.writeFileSync(path.join(dir, 'valid.pdf'), pdf)
  fs.writeFileSync(path.join(dir, 'valid.jpg'), Buffer.from([0xff, 0xd8, 0xff, 0xd9]))
  fs.writeFileSync(path.join(dir, 'malware.exe'), Buffer.from('MZ\x90\x00not-a-document'))
  fs.writeFileSync(path.join(dir, 'fake.pdf.png'), Buffer.from('MZ\x90\x00fake-image'))
  const big = Buffer.alloc(11 * 1024 * 1024, 0x20)
  big.write('%PDF-1.4\n')
  fs.writeFileSync(path.join(dir, 'big-11mb.pdf'), big)
  fs.writeFileSync(path.join(dir, 'empty.pdf'), Buffer.alloc(0))
  fs.writeFileSync(path.join(dir, 'traversal.pdf'), Buffer.from('%PDF-1.4\n%%EOF\n'))
}

export default async function globalSetup(): Promise<void> {
  writeTestFiles()
  clearLoginRateLimit()

  const health = await fetch(`${API_URL}/actuator/health`).catch(() => null)
  if (!health || !health.ok) {
    throw new Error(
      `Backend injoignable sur ${API_URL}/actuator/health. Démarrez Spring Boot (profil dev, port 8082) avant les E2E.`,
    )
  }

  const client = new pg.Client(DB)
  await client.connect()
  try {
    for (const user of E2E_USERS) {
      await client.query(
        `INSERT INTO users (organisation_id, email, password_hash, nom, prenom, role_id, actif)
         SELECT o.id, $1::varchar, $2::varchar, $3::varchar, $4::varchar, r.id, $5::boolean
         FROM organisations o, roles r
         WHERE o.code = $6::varchar AND r.code = $7::varchar
           AND NOT EXISTS (SELECT 1 FROM users u WHERE u.email = $1::varchar)`,
        [user.email, HASH, user.nom, user.prenom, user.actif, user.org, user.role],
      )
      await client.query(`UPDATE users SET actif = $2, password_hash = $3 WHERE email = $1`, [
        user.email,
        user.actif,
        HASH,
      ])
    }

    await client.query(
      `INSERT INTO types_service (organisation_id, code, libelle, delai_jours, tarif_defaut, checklist, workflow_config)
       SELECT sen.id, ts.code, ts.libelle, ts.delai_jours, ts.tarif_defaut, ts.checklist, ts.workflow_config
       FROM types_service ts
       JOIN organisations gnb ON gnb.id = ts.organisation_id AND gnb.code = 'GNB-FR'
       JOIN organisations sen ON sen.code = 'SEN-FR'
       WHERE NOT EXISTS (
         SELECT 1 FROM types_service x WHERE x.organisation_id = sen.id AND x.code = ts.code
       )`,
    )

    await client.query(
      `INSERT INTO config_creneaux (organisation_id, jour_semaine, heure_debut, heure_fin, duree_minutes, quota_max)
       SELECT sen.id, c.jour_semaine, c.heure_debut, c.heure_fin, c.duree_minutes, c.quota_max
       FROM config_creneaux c
       JOIN organisations gnb ON gnb.id = c.organisation_id AND gnb.code = 'GNB-FR'
       JOIN organisations sen ON sen.code = 'SEN-FR'
       WHERE NOT EXISTS (SELECT 1 FROM config_creneaux x WHERE x.organisation_id = sen.id)`,
    )
  } finally {
    await client.end()
  }
}

-- Seed permissions des 5 rôles système alignées sur MvpRoleAuthorizationReference (hypothèse a).
-- ROLE_ADMIN_RESEAU (V17) non modifié.

UPDATE roles
SET permissions = '[
  "usagers:read","usagers:write","usagers:delete","usagers:rgpd-export","usagers:rgpd-anonymise",
  "dossiers:read","dossiers:write","dossiers:validate",
  "documents:read","documents:write",
  "rendezvous:read","rendezvous:write",
  "encaissements:read","encaissements:write","encaissements:export",
  "dashboard:read","admin:read","admin:write","audit:read","tarifs:write"
]'::jsonb
WHERE code = 'ROLE_ADMIN';

UPDATE roles
SET permissions = '[
  "usagers:read","usagers:rgpd-export",
  "dossiers:read","dossiers:validate",
  "documents:read",
  "rendezvous:read",
  "encaissements:read","encaissements:export",
  "dashboard:read","audit:read"
]'::jsonb
WHERE code = 'ROLE_SUPERVISEUR';

UPDATE roles
SET permissions = '[
  "usagers:read","usagers:write","usagers:rgpd-export",
  "dossiers:read","dossiers:write",
  "documents:read","documents:write",
  "rendezvous:read","rendezvous:write",
  "encaissements:read","encaissements:write",
  "dashboard:limited"
]'::jsonb
WHERE code = 'ROLE_AGENT';

UPDATE roles
SET permissions = '[
  "usagers:read",
  "dossiers:read",
  "documents:read",
  "encaissements:read","encaissements:write","encaissements:export",
  "dashboard:recettes"
]'::jsonb
WHERE code = 'ROLE_CAISSIER';

UPDATE roles
SET permissions = '[
  "usagers:read",
  "dossiers:read",
  "rendezvous:read","rendezvous:write"
]'::jsonb
WHERE code = 'ROLE_ACCUEIL';

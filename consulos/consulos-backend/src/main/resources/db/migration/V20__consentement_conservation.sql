-- Consentements usager (append-only) + politique de conservation documentaire

CREATE TABLE usager_consentements (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id     UUID NOT NULL REFERENCES organisations(id),
    usager_id           UUID NOT NULL REFERENCES usagers(id),
    type_consentement   VARCHAR(60) NOT NULL,
    decision            VARCHAR(20) NOT NULL,
    consentement_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    canal               VARCHAR(30),
    commentaire         TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID REFERENCES users(id),
    updated_by          UUID REFERENCES users(id),
    CONSTRAINT chk_usager_consentements_decision
        CHECK (decision IN ('ACCORD', 'REVOCATION')),
    CONSTRAINT chk_usager_consentements_canal
        CHECK (canal IS NULL OR canal IN ('GUICHET', 'TELEPHONE', 'EMAIL', 'PORTAIL')),
    CONSTRAINT chk_usager_consentements_type
        CHECK (type_consentement IN (
            'TRAITEMENT_DONNEES_PERSONNELLES',
            'CONSERVATION_PIECES',
            'CONTACT_EMAIL_SMS'
        ))
);

CREATE INDEX idx_usager_consentements_org_usager
    ON usager_consentements (organisation_id, usager_id, created_at DESC);

CREATE TABLE organisation_conservation_documentaire (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id UUID NOT NULL REFERENCES organisations(id),
    type_document   VARCHAR(60) NOT NULL,
    duree_mois      INTEGER NOT NULL,
    actif           BOOLEAN NOT NULL DEFAULT true,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID REFERENCES users(id),
    updated_by      UUID REFERENCES users(id),
    CONSTRAINT uq_org_conservation_type UNIQUE (organisation_id, type_document),
    CONSTRAINT chk_org_conservation_duree CHECK (duree_mois BETWEEN 1 AND 600),
    CONSTRAINT chk_org_conservation_type CHECK (type_document IN (
        'PASSEPORT',
        'CNI',
        'TITRE_SEJOUR',
        'ACTE_ETAT_CIVIL',
        'JUSTIFICATIF_DOMICILE',
        'AUTRE'
    ))
);

CREATE INDEX idx_org_conservation_org
    ON organisation_conservation_documentaire (organisation_id);

-- Seed 84 mois pour toutes les organisations existantes
INSERT INTO organisation_conservation_documentaire (
    id, organisation_id, type_document, duree_mois, actif, created_at, updated_at
)
SELECT gen_random_uuid(), o.id, t.type_document, 84, true, NOW(), NOW()
FROM organisations o
CROSS JOIN (
    VALUES
        ('PASSEPORT'),
        ('CNI'),
        ('TITRE_SEJOUR'),
        ('ACTE_ETAT_CIVIL'),
        ('JUSTIFICATIF_DOMICILE'),
        ('AUTRE')
) AS t(type_document);

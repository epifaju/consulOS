-- C1 — File d'attente électronique (tickets guichet, indépendants des RDV)
CREATE TABLE file_tickets (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id UUID NOT NULL REFERENCES organisations(id),
    numero_jour     INTEGER NOT NULL,
    date_file       DATE NOT NULL,
    statut          VARCHAR(20) NOT NULL,
    usager_id       UUID REFERENCES usagers(id),
    rdv_id          UUID REFERENCES rendezvous(id),
    type_service    VARCHAR(200) NOT NULL,
    priorite        INTEGER NOT NULL DEFAULT 0,
    guichet         VARCHAR(100),
    agent_id        UUID REFERENCES users(id),
    appele_at       TIMESTAMPTZ,
    termine_at      TIMESTAMPTZ,
    nom_affiche     VARCHAR(200),
    created_at      TIMESTAMPTZ DEFAULT NOW(),
    updated_at      TIMESTAMPTZ DEFAULT NOW(),
    created_by      UUID REFERENCES users(id),
    updated_by      UUID REFERENCES users(id),
    CONSTRAINT uq_file_tickets_org_date_numero UNIQUE (organisation_id, date_file, numero_jour)
);

CREATE INDEX idx_file_tickets_org_date_statut
    ON file_tickets (organisation_id, date_file, statut);

CREATE INDEX idx_file_tickets_org_date_priorite
    ON file_tickets (organisation_id, date_file, priorite DESC, numero_jour ASC);

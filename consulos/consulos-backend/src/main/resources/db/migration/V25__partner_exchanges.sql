-- D1 — Façades partenaires OFPRA / DGFiP (journal des échanges)
CREATE TABLE partner_exchanges (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id     UUID NOT NULL REFERENCES organisations(id),
    dossier_id          UUID NOT NULL REFERENCES dossiers(id),
    partner             VARCHAR(20) NOT NULL,
    direction           VARCHAR(20) NOT NULL,
    request_fingerprint VARCHAR(128) NOT NULL,
    status              VARCHAR(20) NOT NULL,
    result_code         VARCHAR(64),
    result_label        VARCHAR(255),
    created_at          TIMESTAMPTZ DEFAULT NOW(),
    updated_at          TIMESTAMPTZ DEFAULT NOW(),
    created_by          UUID REFERENCES users(id),
    updated_by          UUID REFERENCES users(id),
    CONSTRAINT chk_partner_exchanges_partner CHECK (partner IN ('OFPRA', 'DGFIP')),
    CONSTRAINT chk_partner_exchanges_direction CHECK (direction IN ('OUTBOUND')),
    CONSTRAINT chk_partner_exchanges_status CHECK (
        status IN ('PENDING', 'FOUND', 'NOT_FOUND', 'UNKNOWN', 'ERROR', 'TIMEOUT')
    )
);

CREATE INDEX idx_partner_exchanges_org_dossier
    ON partner_exchanges (organisation_id, dossier_id, created_at DESC);

CREATE INDEX idx_partner_exchanges_org_id
    ON partner_exchanges (organisation_id, id);

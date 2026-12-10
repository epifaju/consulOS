-- D2 — IA assistive (requêtes journalisées, sans stockage du prompt/réponse complets)
CREATE TABLE ai_assist_requests (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id     UUID NOT NULL REFERENCES organisations(id),
    dossier_id          UUID NOT NULL REFERENCES dossiers(id),
    kind                VARCHAR(40) NOT NULL,
    provider            VARCHAR(20) NOT NULL,
    status              VARCHAR(20) NOT NULL,
    input_fingerprint   VARCHAR(128),
    output_chars        INTEGER,
    error_code          VARCHAR(50),
    created_at          TIMESTAMPTZ DEFAULT NOW(),
    updated_at          TIMESTAMPTZ DEFAULT NOW(),
    created_by          UUID REFERENCES users(id),
    updated_by          UUID REFERENCES users(id)
);

CREATE INDEX idx_ai_assist_requests_org_dossier_created
    ON ai_assist_requests (organisation_id, dossier_id, created_at DESC);

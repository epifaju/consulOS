-- Droit à l'oubli (RGPD) : colonnes d'anonymisation sur usagers
ALTER TABLE usagers
    ADD COLUMN anonymise_at TIMESTAMPTZ NULL,
    ADD COLUMN anonymise_par UUID NULL REFERENCES users(id),
    ADD COLUMN anonymisation_motif TEXT NULL;

CREATE INDEX idx_usagers_org_anonymises
    ON usagers (organisation_id)
    WHERE anonymise_at IS NOT NULL;

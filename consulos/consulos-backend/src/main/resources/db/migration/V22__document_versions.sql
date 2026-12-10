-- B1 : historique des versions de fichiers documents (archivage MinIO, pas de delete sur replace)

CREATE TABLE document_versions (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id  UUID NOT NULL REFERENCES organisations(id),
    document_id      UUID NOT NULL REFERENCES documents(id),
    version_number   INTEGER NOT NULL,
    nom_fichier      VARCHAR(255) NOT NULL,
    nom_original     VARCHAR(255) NOT NULL,
    mime_type        VARCHAR(100),
    taille_octets    BIGINT,
    chemin_stockage  VARCHAR(500) NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID REFERENCES users(id),
    CONSTRAINT uq_document_versions_document_version UNIQUE (document_id, version_number)
);

CREATE INDEX idx_document_versions_org_document
    ON document_versions (organisation_id, document_id);

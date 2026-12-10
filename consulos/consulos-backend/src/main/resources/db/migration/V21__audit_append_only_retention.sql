-- A3 : audit_logs append-only + rétention paramétrable par organisation

CREATE TABLE organisation_audit_settings (
    organisation_id UUID PRIMARY KEY REFERENCES organisations(id),
    retention_years INT NOT NULL DEFAULT 5
        CHECK (retention_years >= 1 AND retention_years <= 30),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by      UUID REFERENCES users(id)
);

CREATE TABLE audit_retention_runs (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id      UUID NOT NULL REFERENCES organisations(id),
    started_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    finished_at          TIMESTAMPTZ,
    dry_run              BOOLEAN NOT NULL DEFAULT false,
    candidates_count     INT NOT NULL DEFAULT 0,
    deleted_count        INT NOT NULL DEFAULT 0,
    triggered_by         VARCHAR(10) NOT NULL
        CHECK (triggered_by IN ('JOB', 'ADMIN')),
    triggered_by_user_id UUID REFERENCES users(id)
);

CREATE INDEX idx_audit_retention_runs_org_started
    ON audit_retention_runs (organisation_id, started_at DESC);

-- Bypass contrôlé pour purge_audit_logs (SECURITY DEFINER + GUC transaction-local)
CREATE OR REPLACE FUNCTION prevent_audit_logs_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF current_setting('consulos.allow_audit_purge', true) = 'on' AND TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RAISE EXCEPTION 'audit_logs_append_only';
END;
$$;

DROP TRIGGER IF EXISTS trg_audit_logs_append_only ON audit_logs;
CREATE TRIGGER trg_audit_logs_append_only
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW
    EXECUTE FUNCTION prevent_audit_logs_mutation();

-- Seule voie de DELETE : bornée à organisation_id non NULL
CREATE OR REPLACE FUNCTION purge_audit_logs(p_org UUID, p_before TIMESTAMPTZ)
RETURNS INT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    deleted_count INT;
BEGIN
    IF p_org IS NULL THEN
        RAISE EXCEPTION 'purge_audit_logs: organisation_id required';
    END IF;

    PERFORM set_config('consulos.allow_audit_purge', 'on', true);

    DELETE FROM audit_logs
    WHERE organisation_id = p_org
      AND organisation_id IS NOT NULL
      AND created_at < p_before;

    GET DIAGNOSTICS deleted_count = ROW_COUNT;
    RETURN deleted_count;
END;
$$;

REVOKE ALL ON FUNCTION purge_audit_logs(UUID, TIMESTAMPTZ) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION purge_audit_logs(UUID, TIMESTAMPTZ) TO CURRENT_USER;

-- REVOKE UPDATE/DELETE sur le rôle applicatif s'il existe et n'est pas propriétaire de la table
DO $$
DECLARE
    owner_name TEXT;
    role_name  TEXT;
BEGIN
    SELECT pg_get_userbyid(c.relowner)
    INTO owner_name
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE c.relname = 'audit_logs'
      AND n.nspname = 'public';

    FOREACH role_name IN ARRAY ARRAY['consulos_app', 'app', 'consulos']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = role_name)
           AND role_name IS DISTINCT FROM owner_name THEN
            EXECUTE format('REVOKE UPDATE, DELETE ON audit_logs FROM %I', role_name);
            EXECUTE format('GRANT INSERT, SELECT ON audit_logs TO %I', role_name);
            EXECUTE format('GRANT EXECUTE ON FUNCTION purge_audit_logs(UUID, TIMESTAMPTZ) TO %I', role_name);
        END IF;
    END LOOP;
END $$;

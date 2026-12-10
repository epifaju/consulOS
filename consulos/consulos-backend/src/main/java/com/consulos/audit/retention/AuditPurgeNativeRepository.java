package com.consulos.audit.retention;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Accès SQL natif pour le comptage et la purge via {@code purge_audit_logs}.
 * Ne passe jamais par {@code AuditLogRepository.delete*}.
 */
@Repository
public class AuditPurgeNativeRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public int countCandidates(UUID organisationId, OffsetDateTime before) {
        Number count = (Number) entityManager.createNativeQuery("""
                        SELECT COUNT(*) FROM audit_logs
                        WHERE organisation_id = :orgId
                          AND organisation_id IS NOT NULL
                          AND created_at < :before
                        """)
                .setParameter("orgId", organisationId)
                .setParameter("before", before)
                .getSingleResult();
        return count.intValue();
    }

    public int purgeViaSqlFunction(UUID organisationId, OffsetDateTime before) {
        Number deleted = (Number) entityManager.createNativeQuery(
                        "SELECT purge_audit_logs(:orgId, :before)")
                .setParameter("orgId", organisationId)
                .setParameter("before", before)
                .getSingleResult();
        return deleted.intValue();
    }
}

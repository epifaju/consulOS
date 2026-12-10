package com.consulos.organisation.conservation;

import com.consulos.document.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Lecture seule des documents pour le signalement d'échéances (pas de purge).
 */
public interface OrganisationConservationDocumentRepository extends JpaRepository<DocumentEntity, UUID> {

    @Query("""
            SELECT d FROM DocumentEntity d
            WHERE d.organisationId = :organisationId
              AND d.actif = true
            ORDER BY d.createdAt ASC
            """)
    List<DocumentEntity> findActiveByOrganisation(@Param("organisationId") UUID organisationId);
}

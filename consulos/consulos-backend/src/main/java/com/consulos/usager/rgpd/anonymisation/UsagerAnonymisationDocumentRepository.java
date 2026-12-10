package com.consulos.usager.rgpd.anonymisation;

import com.consulos.document.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UsagerAnonymisationDocumentRepository extends JpaRepository<DocumentEntity, UUID> {

    @Query("""
            SELECT d FROM DocumentEntity d
            WHERE d.organisationId = :organisationId
              AND d.usagerId = :usagerId
            ORDER BY d.createdAt DESC
            """)
    List<DocumentEntity> findAllByOrganisationAndUsager(
            @Param("organisationId") UUID organisationId,
            @Param("usagerId") UUID usagerId
    );
}

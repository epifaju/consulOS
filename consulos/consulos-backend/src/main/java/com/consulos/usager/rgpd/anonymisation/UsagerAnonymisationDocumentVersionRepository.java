package com.consulos.usager.rgpd.anonymisation;

import com.consulos.document.version.DocumentVersionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UsagerAnonymisationDocumentVersionRepository extends JpaRepository<DocumentVersionEntity, UUID> {

    @Query("""
            SELECT v FROM DocumentVersionEntity v
            WHERE v.organisationId = :organisationId
              AND v.documentId IN (
                  SELECT d.id FROM DocumentEntity d
                  WHERE d.organisationId = :organisationId
                    AND d.usagerId = :usagerId
              )
            """)
    List<DocumentVersionEntity> findAllByOrganisationAndUsagerDocuments(
            @Param("organisationId") UUID organisationId,
            @Param("usagerId") UUID usagerId
    );
}

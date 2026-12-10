package com.consulos.document.version;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersionEntity, UUID> {

    List<DocumentVersionEntity> findByOrganisationIdAndDocumentIdOrderByVersionNumberDesc(
            UUID organisationId,
            UUID documentId
    );

    Optional<DocumentVersionEntity> findByOrganisationIdAndDocumentIdAndVersionNumber(
            UUID organisationId,
            UUID documentId,
            Integer versionNumber
    );
}

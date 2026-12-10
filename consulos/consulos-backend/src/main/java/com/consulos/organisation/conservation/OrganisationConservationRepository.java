package com.consulos.organisation.conservation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganisationConservationRepository extends JpaRepository<OrganisationConservationEntity, UUID> {

    List<OrganisationConservationEntity> findByOrganisationIdOrderByTypeDocumentAsc(UUID organisationId);

    Optional<OrganisationConservationEntity> findByOrganisationIdAndTypeDocument(
            UUID organisationId,
            TypeDocumentConservation typeDocument
    );
}

package com.consulos.partners.exchange;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PartnerExchangeRepository extends JpaRepository<PartnerExchangeEntity, UUID> {

    Optional<PartnerExchangeEntity> findByIdAndOrganisationId(UUID id, UUID organisationId);

    Page<PartnerExchangeEntity> findByOrganisationIdAndDossierIdOrderByCreatedAtDesc(
            UUID organisationId,
            UUID dossierId,
            Pageable pageable
    );
}

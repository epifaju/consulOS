package com.consulos.usager.consentement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UsagerConsentementRepository extends JpaRepository<UsagerConsentementEntity, UUID> {

    List<UsagerConsentementEntity> findByOrganisationIdAndUsagerIdOrderByConsentementAtDescCreatedAtDesc(
            UUID organisationId,
            UUID usagerId
    );
}

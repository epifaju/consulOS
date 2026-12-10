package com.consulos.usager.rgpd.anonymisation;

import com.consulos.usager.consentement.UsagerConsentementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UsagerAnonymisationConsentementRepository extends JpaRepository<UsagerConsentementEntity, UUID> {

    @Query("""
            SELECT c FROM UsagerConsentementEntity c
            WHERE c.organisationId = :organisationId
              AND c.usagerId = :usagerId
            """)
    List<UsagerConsentementEntity> findAllByOrganisationAndUsager(
            @Param("organisationId") UUID organisationId,
            @Param("usagerId") UUID usagerId
    );
}

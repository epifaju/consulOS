package com.consulos.audit.retention;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditRetentionRunRepository extends JpaRepository<AuditRetentionRunEntity, UUID> {

    Page<AuditRetentionRunEntity> findByOrganisationId(UUID organisationId, Pageable pageable);
}

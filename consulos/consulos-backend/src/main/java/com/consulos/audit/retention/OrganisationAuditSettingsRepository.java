package com.consulos.audit.retention;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrganisationAuditSettingsRepository extends JpaRepository<OrganisationAuditSettingsEntity, UUID> {
}

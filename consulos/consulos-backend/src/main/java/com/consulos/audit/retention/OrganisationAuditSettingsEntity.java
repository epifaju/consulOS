package com.consulos.audit.retention;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "organisation_audit_settings")
public class OrganisationAuditSettingsEntity {

    @Id
    @Column(name = "organisation_id", nullable = false)
    private UUID organisationId;

    @Column(name = "retention_years", nullable = false)
    private int retentionYears;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "updated_by")
    private UUID updatedBy;
}

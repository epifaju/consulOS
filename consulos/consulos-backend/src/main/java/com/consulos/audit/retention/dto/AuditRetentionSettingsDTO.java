package com.consulos.audit.retention.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AuditRetentionSettingsDTO(
        UUID organisationId,
        int retentionYears,
        OffsetDateTime updatedAt,
        UUID updatedBy
) {
}

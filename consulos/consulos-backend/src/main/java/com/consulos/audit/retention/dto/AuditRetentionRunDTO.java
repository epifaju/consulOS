package com.consulos.audit.retention.dto;

import com.consulos.audit.retention.AuditRetentionTrigger;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AuditRetentionRunDTO(
        UUID id,
        UUID organisationId,
        OffsetDateTime startedAt,
        OffsetDateTime finishedAt,
        boolean dryRun,
        int candidatesCount,
        int deletedCount,
        AuditRetentionTrigger triggeredBy,
        UUID triggeredByUserId
) {
}

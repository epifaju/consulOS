package com.consulos.audit.retention.dto;

import java.util.UUID;

public record AuditRetentionPurgeResultDTO(
        int candidatesCount,
        int deletedCount,
        UUID runId
) {
}

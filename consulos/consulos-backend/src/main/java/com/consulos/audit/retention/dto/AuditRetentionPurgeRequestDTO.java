package com.consulos.audit.retention.dto;

public record AuditRetentionPurgeRequestDTO(
        Boolean dryRun
) {
}

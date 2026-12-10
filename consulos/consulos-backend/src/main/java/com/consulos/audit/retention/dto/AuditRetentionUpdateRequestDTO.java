package com.consulos.audit.retention.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AuditRetentionUpdateRequestDTO(
        @NotNull
        @Min(1)
        @Max(30)
        Integer retentionYears
) {
}

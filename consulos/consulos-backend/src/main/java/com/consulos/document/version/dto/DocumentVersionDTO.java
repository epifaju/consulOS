package com.consulos.document.version.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentVersionDTO(
        UUID documentId,
        Integer versionNumber,
        String nomOriginal,
        String mimeType,
        Long tailleOctets,
        OffsetDateTime createdAt,
        UUID createdBy,
        @JsonProperty("isCurrent") boolean isCurrent
) {
}

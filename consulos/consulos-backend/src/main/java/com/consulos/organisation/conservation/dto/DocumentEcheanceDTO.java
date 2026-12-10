package com.consulos.organisation.conservation.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentEcheanceDTO(
        UUID documentId,
        UUID usagerId,
        UUID dossierId,
        String typeDocument,
        String nomOriginal,
        OffsetDateTime createdAt,
        OffsetDateTime echeanceAt,
        Integer dureeMoisAppliquee,
        boolean politiqueActive
) {
}

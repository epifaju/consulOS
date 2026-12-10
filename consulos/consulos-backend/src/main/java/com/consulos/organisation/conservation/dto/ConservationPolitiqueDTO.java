package com.consulos.organisation.conservation.dto;

import com.consulos.organisation.conservation.TypeDocumentConservation;

import java.time.LocalDateTime;
import java.util.UUID;

public record ConservationPolitiqueDTO(
        UUID id,
        TypeDocumentConservation typeDocument,
        Integer dureeMois,
        Boolean actif,
        LocalDateTime updatedAt
) {
}

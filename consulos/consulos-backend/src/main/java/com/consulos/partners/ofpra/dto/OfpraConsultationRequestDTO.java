package com.consulos.partners.ofpra.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record OfpraConsultationRequestDTO(
        @NotNull UUID dossierId,
        @Size(max = 100) String referenceExterne,
        @NotNull UUID usagerId
) {
}

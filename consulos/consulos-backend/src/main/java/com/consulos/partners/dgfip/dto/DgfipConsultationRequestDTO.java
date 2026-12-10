package com.consulos.partners.dgfip.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record DgfipConsultationRequestDTO(
        @NotNull UUID dossierId,
        @Size(max = 100) String identifiantFiscal,
        @Size(max = 20) String periode,
        @NotNull UUID usagerId
) {
}

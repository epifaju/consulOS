package com.consulos.usager.rgpd.anonymisation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsagerAnonymisationRequestDTO(
        @NotBlank
        @Size(min = 10, max = 500)
        String motif
) {
}

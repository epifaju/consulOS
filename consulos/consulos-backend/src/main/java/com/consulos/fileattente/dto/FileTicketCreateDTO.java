package com.consulos.fileattente.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record FileTicketCreateDTO(
        UUID usagerId,
        UUID rdvId,
        @Size(max = 200) String typeService,
        @Size(max = 200) String motif,
        @Min(0) @Max(100) Integer priorite,
        @Size(max = 100) String guichetCible,
        @Size(max = 200) String nomAffiche
) {
}

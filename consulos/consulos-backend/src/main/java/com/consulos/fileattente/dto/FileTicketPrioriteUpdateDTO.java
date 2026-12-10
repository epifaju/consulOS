package com.consulos.fileattente.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record FileTicketPrioriteUpdateDTO(
        @NotNull @Min(0) @Max(100) Integer priorite
) {
}

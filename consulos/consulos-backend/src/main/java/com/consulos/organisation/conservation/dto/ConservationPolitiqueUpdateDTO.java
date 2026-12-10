package com.consulos.organisation.conservation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ConservationPolitiqueUpdateDTO(
        @NotNull @Min(1) @Max(600) Integer dureeMois,
        @NotNull Boolean actif
) {
}

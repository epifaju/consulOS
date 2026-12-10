package com.consulos.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiDraftHelpRequestDTO(
        @NotBlank @Size(max = 4000) String draft,
        @Size(max = 500) String instruction,
        @Size(max = 10) String locale
) {
}

package com.consulos.ai.dto;

import jakarta.validation.constraints.Size;

public record AiSummaryRequestDTO(
        @Size(max = 10) String locale
) {
}

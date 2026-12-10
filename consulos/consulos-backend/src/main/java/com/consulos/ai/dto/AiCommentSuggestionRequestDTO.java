package com.consulos.ai.dto;

import jakarta.validation.constraints.Size;

public record AiCommentSuggestionRequestDTO(
        @Size(max = 500) String intent,
        @Size(max = 10) String locale
) {
}

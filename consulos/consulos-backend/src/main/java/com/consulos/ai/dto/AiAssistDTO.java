package com.consulos.ai.dto;

import com.consulos.ai.AiAssistKind;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AiAssistDTO(
        UUID requestId,
        UUID dossierId,
        AiAssistKind kind,
        String text,
        String provider,
        String model,
        OffsetDateTime createdAt,
        String disclaimer
) {
}

package com.consulos.ai.dto;

import java.util.List;

public record AiStatusDTO(
        boolean enabled,
        String provider,
        boolean allowExternal,
        List<String> capabilities
) {
}

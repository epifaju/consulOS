package com.consulos.ai;

import com.consulos.common.BusinessException;
import org.springframework.http.HttpStatus;

/**
 * Provider local (ex. Ollama). Loopback autorisé sans {@code allow-external} ;
 * URL hors loopback nécessite {@code consulos.ai.allow-external=true}.
 */
public class LocalAiAssistProvider implements AiAssistProvider {

    public static final String PROVIDER_NAME = "local";

    private final AiProperties properties;

    public LocalAiAssistProvider(AiProperties properties) {
        this.properties = properties;
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public AiAssistProviderResult assist(AiAssistKind kind, AiDossierContext context) {
        String baseUrl = properties.getLocal().getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new BusinessException(
                    "AI_PROVIDER_ERROR",
                    "Provider local IA non configuré (consulos.ai.local.base-url)",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }
        throw new BusinessException(
                "AI_PROVIDER_ERROR",
                "Provider local IA non opérationnel en mode stub",
                HttpStatus.SERVICE_UNAVAILABLE
        );
    }
}

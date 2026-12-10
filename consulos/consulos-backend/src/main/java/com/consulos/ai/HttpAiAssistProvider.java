package com.consulos.ai;

import com.consulos.common.BusinessException;
import org.springframework.http.HttpStatus;

/**
 * Provider HTTP externe. Non appelé si {@code consulos.ai.allow-external=false}
 * (bloqué en amont par {@link AiAssistService}).
 */
public class HttpAiAssistProvider implements AiAssistProvider {

    public static final String PROVIDER_NAME = "http";

    private final AiProperties properties;

    public HttpAiAssistProvider(AiProperties properties) {
        this.properties = properties;
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public AiAssistProviderResult assist(AiAssistKind kind, AiDossierContext context) {
        String baseUrl = properties.getHttp().getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new BusinessException(
                    "AI_PROVIDER_ERROR",
                    "Provider HTTP IA non configuré (AI_HTTP_BASE_URL)",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }
        // Stub contractuel : pas d'appel live obligatoire en Vague D.
        throw new BusinessException(
                "AI_PROVIDER_ERROR",
                "Provider HTTP IA non opérationnel en mode stub",
                HttpStatus.SERVICE_UNAVAILABLE
        );
    }
}

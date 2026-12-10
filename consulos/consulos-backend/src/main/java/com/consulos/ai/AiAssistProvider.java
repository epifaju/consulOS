package com.consulos.ai;

public interface AiAssistProvider {

    String providerName();

    AiAssistProviderResult assist(AiAssistKind kind, AiDossierContext context);
}

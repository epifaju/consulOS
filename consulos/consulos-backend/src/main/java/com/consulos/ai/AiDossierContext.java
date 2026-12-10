package com.consulos.ai;

import java.util.List;

/**
 * Payload minimisé envoyé au provider (pas de binaire MinIO, pas de PII complète).
 */
public record AiDossierContext(
        String reference,
        String statut,
        String typeServiceCode,
        String typeServiceLibelle,
        String priorite,
        List<String> recentCommentExcerpts,
        String locale,
        String intent,
        String draft,
        String instruction
) {
}

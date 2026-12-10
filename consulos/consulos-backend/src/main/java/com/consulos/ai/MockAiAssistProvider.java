package com.consulos.ai;

import java.util.Locale;
import java.util.Objects;

/**
 * Provider déterministe pour CI et défaut sûr (aucune sortie réseau).
 */
public class MockAiAssistProvider implements AiAssistProvider {

    public static final String MODEL = "mock";
    public static final String PROVIDER_NAME = "mock";

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public AiAssistProviderResult assist(AiAssistKind kind, AiDossierContext context) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(context, "context");
        String locale = normalizeLocale(context.locale());
        String reference = context.reference() != null ? context.reference() : "N/A";
        String statut = context.statut() != null ? context.statut() : "UNKNOWN";
        String type = context.typeServiceCode() != null ? context.typeServiceCode() : "SERVICE";

        String text = switch (kind) {
            case SUMMARY -> summary(locale, reference, statut, type);
            case COMMENT_SUGGESTION -> commentSuggestion(locale, reference, statut, context.intent());
            case DRAFT_HELP -> draftHelp(locale, reference, context.draft(), context.instruction());
        };
        return new AiAssistProviderResult(text, MODEL);
    }

    private static String summary(String locale, String reference, String statut, String type) {
        return switch (locale) {
            case "en" -> "Mock summary for dossier " + reference
                    + " (status=" + statut + ", service=" + type
                    + "). Assistive draft only — no automated decision.";
            case "pt" -> "Resumo mock do processo " + reference
                    + " (estado=" + statut + ", serviço=" + type
                    + "). Apenas assistência — sem decisão automática.";
            default -> "Résumé mock du dossier " + reference
                    + " (statut=" + statut + ", service=" + type
                    + "). Aide à la rédaction uniquement — aucune décision automatique.";
        };
    }

    private static String commentSuggestion(String locale, String reference, String statut, String intent) {
        String intentPart = (intent == null || intent.isBlank()) ? "" : " Intent: " + intent.trim() + ".";
        return switch (locale) {
            case "en" -> "Suggested comment for " + reference + " [" + statut + "]."
                    + intentPart + " Please review before inserting.";
            case "pt" -> "Sugestão de comentário para " + reference + " [" + statut + "]."
                    + intentPart + " Reveja antes de inserir.";
            default -> "Suggestion de commentaire pour " + reference + " [" + statut + "]."
                    + intentPart + " À relire avant insertion.";
        };
    }

    private static String draftHelp(String locale, String reference, String draft, String instruction) {
        String draftSnippet = truncate(draft, 120);
        String instructionPart = (instruction == null || instruction.isBlank())
                ? ""
                : " (" + truncate(instruction, 80) + ")";
        return switch (locale) {
            case "en" -> "Rewritten draft for " + reference + instructionPart + ": " + draftSnippet;
            case "pt" -> "Rascunho reformulado para " + reference + instructionPart + ": " + draftSnippet;
            default -> "Brouillon reformulé pour " + reference + instructionPart + " : " + draftSnippet;
        };
    }

    static String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) {
            return "fr";
        }
        String lang = locale.trim().toLowerCase(Locale.ROOT);
        if (lang.startsWith("en")) {
            return "en";
        }
        if (lang.startsWith("pt")) {
            return "pt";
        }
        return "fr";
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        if (trimmed.length() <= max) {
            return trimmed;
        }
        return trimmed.substring(0, max) + "…";
    }
}

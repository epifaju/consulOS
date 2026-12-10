package com.consulos.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MockAiAssistProviderTest {

    private final MockAiAssistProvider provider = new MockAiAssistProvider();

    @Test
    void summary_isDeterministicForSameContext() {
        AiDossierContext ctx = context("fr", null, null, null);
        AiAssistProviderResult a = provider.assist(AiAssistKind.SUMMARY, ctx);
        AiAssistProviderResult b = provider.assist(AiAssistKind.SUMMARY, ctx);

        assertThat(a.model()).isEqualTo("mock");
        assertThat(a.text()).isEqualTo(b.text());
        assertThat(a.text()).contains("DOS-2026-001");
        assertThat(a.text()).contains("EN_REVUE");
    }

    @Test
    void commentSuggestion_includesIntent() {
        AiDossierContext ctx = context("en", "ask for missing docs", null, null);
        AiAssistProviderResult result = provider.assist(AiAssistKind.COMMENT_SUGGESTION, ctx);

        assertThat(result.text()).contains("DOS-2026-001");
        assertThat(result.text()).contains("ask for missing docs");
    }

    @Test
    void draftHelp_rewritesDraft() {
        AiDossierContext ctx = context("fr", null, "Merci de compléter le dossier.", "ton neutre");
        AiAssistProviderResult result = provider.assist(AiAssistKind.DRAFT_HELP, ctx);

        assertThat(result.text()).contains("Merci de compléter le dossier.");
        assertThat(result.text()).contains("ton neutre");
    }

    private static AiDossierContext context(String locale, String intent, String draft, String instruction) {
        return new AiDossierContext(
                "DOS-2026-001",
                "EN_REVUE",
                "PASSEPORT",
                "Passeport",
                "NORMALE",
                List.of("Pièce manquante"),
                locale,
                intent,
                draft,
                instruction
        );
    }
}

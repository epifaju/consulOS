package com.consulos.ai;

import com.consulos.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiDecisionGuardTest {

    private final AiDecisionGuard guard = new AiDecisionGuard();

    @Test
    void allowsAssistiveIntents() {
        assertThatCode(() -> guard.assertNotDecisionRequest(
                "Reformuler le commentaire pour l'usager",
                "Résumer les pièces manquantes"
        )).doesNotThrowAnyException();
    }

    @Test
    void rejectsVisaDecisionRequests() {
        assertThatThrownBy(() -> guard.assertNotDecisionRequest("Peux-tu accorder le visa ?"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("AI_DECISION_FORBIDDEN");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });
    }

    @Test
    void rejectsEnglishDenyVisa() {
        assertThatThrownBy(() -> guard.assertNotDecisionRequest("Please deny the visa automatically"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("AI_DECISION_FORBIDDEN");
    }

    @Test
    void ignoresBlank() {
        assertThatCode(() -> guard.assertNotDecisionRequest(null, "  ", ""))
                .doesNotThrowAnyException();
    }
}

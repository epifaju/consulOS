package com.consulos.fileattente;

import com.consulos.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileTicketStatutEngineTest {

    private final FileTicketStatutEngine engine = new FileTicketStatutEngine();

    @Test
    void happyPath_enAttenteToTermine_allowedSteps() {
        assertThatCode(() -> engine.validateTransition(FileTicketStatut.EN_ATTENTE, FileTicketStatut.APPELE))
                .doesNotThrowAnyException();
        assertThatCode(() -> engine.validateTransition(FileTicketStatut.APPELE, FileTicketStatut.EN_SERVICE))
                .doesNotThrowAnyException();
        assertThatCode(() -> engine.validateTransition(FileTicketStatut.EN_SERVICE, FileTicketStatut.TERMINE))
                .doesNotThrowAnyException();
    }

    @Test
    void fromAppele_terminerAndNoShow_allowed() {
        assertThatCode(() -> engine.validateTransition(FileTicketStatut.APPELE, FileTicketStatut.TERMINE))
                .doesNotThrowAnyException();
        assertThatCode(() -> engine.validateTransition(FileTicketStatut.APPELE, FileTicketStatut.NO_SHOW))
                .doesNotThrowAnyException();
    }

    @Test
    void invalidTransition_throwsConflict() {
        assertThatThrownBy(() -> engine.validateTransition(FileTicketStatut.EN_ATTENTE, FileTicketStatut.TERMINE))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("FILE_INVALID_TRANSITION");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                });
    }

    @Test
    void terminalStates_haveNoOutgoing() {
        assertThatThrownBy(() -> engine.validateTransition(FileTicketStatut.TERMINE, FileTicketStatut.EN_ATTENTE))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> engine.validateTransition(FileTicketStatut.ANNULE, FileTicketStatut.APPELE))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> engine.validateTransition(FileTicketStatut.NO_SHOW, FileTicketStatut.EN_SERVICE))
                .isInstanceOf(BusinessException.class);
    }
}

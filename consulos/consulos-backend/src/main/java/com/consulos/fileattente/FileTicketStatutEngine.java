package com.consulos.fileattente;

import com.consulos.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

@Component
public class FileTicketStatutEngine {

    private static final Map<FileTicketStatut, Set<FileTicketStatut>> TRANSITIONS = new EnumMap<>(FileTicketStatut.class);

    static {
        TRANSITIONS.put(FileTicketStatut.EN_ATTENTE, Set.of(
                FileTicketStatut.APPELE,
                FileTicketStatut.ANNULE
        ));
        TRANSITIONS.put(FileTicketStatut.APPELE, Set.of(
                FileTicketStatut.EN_SERVICE,
                FileTicketStatut.TERMINE,
                FileTicketStatut.NO_SHOW,
                FileTicketStatut.ANNULE
        ));
        TRANSITIONS.put(FileTicketStatut.EN_SERVICE, Set.of(
                FileTicketStatut.TERMINE
        ));
    }

    public void validateTransition(FileTicketStatut statutActuel, FileTicketStatut nouveauStatut) {
        Set<FileTicketStatut> allowed = TRANSITIONS.get(statutActuel);
        if (allowed == null || !allowed.contains(nouveauStatut)) {
            throw new BusinessException(
                    "FILE_INVALID_TRANSITION",
                    "Transition " + statutActuel + " → " + nouveauStatut + " non autorisée",
                    HttpStatus.CONFLICT
            );
        }
    }
}

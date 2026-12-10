package com.consulos.fileattente;

import com.consulos.fileattente.dto.FileTicketDTO;
import com.consulos.fileattente.dto.FileTicketEventDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class FileAttenteRealtimePublisher {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Publie un event minimal (ids / statut) — jamais {@code nomAffiche} ni autre PII.
     */
    public void publish(UUID organisationId, String eventType, FileTicketDTO ticket) {
        try {
            FileTicketEventDTO event = new FileTicketEventDTO(
                    eventType,
                    ticket.id(),
                    ticket.numeroJour(),
                    organisationId,
                    ticket.statut()
            );
            messagingTemplate.convertAndSend("/topic/file." + organisationId, event);
        } catch (Exception ex) {
            log.debug("Push WS file d'attente ignoré org={}: {}", organisationId, ex.getMessage());
        }
    }
}

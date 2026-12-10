package com.consulos.fileattente.dto;

import com.consulos.fileattente.FileTicketStatut;

import java.util.UUID;

/**
 * Event WS léger (sans PII) — le client recharge le détail via HTTP.
 */
public record FileTicketEventDTO(
        String eventType,
        UUID ticketId,
        Integer numeroJour,
        UUID organisationId,
        FileTicketStatut statut
) {
}

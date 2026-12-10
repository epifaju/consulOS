package com.consulos.fileattente.dto;

import com.consulos.fileattente.FileTicketStatut;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record FileTicketDTO(
        UUID id,
        Integer numeroJour,
        LocalDate dateFile,
        FileTicketStatut statut,
        UUID usagerId,
        UUID rdvId,
        String typeService,
        Integer priorite,
        String guichet,
        UUID agentId,
        LocalDateTime appeleAt,
        LocalDateTime termineAt,
        String nomAffiche,
        LocalDateTime createdAt
) {
}

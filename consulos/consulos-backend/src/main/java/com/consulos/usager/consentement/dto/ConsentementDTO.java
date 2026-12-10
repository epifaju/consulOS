package com.consulos.usager.consentement.dto;

import com.consulos.usager.consentement.ConsentementCanal;
import com.consulos.usager.consentement.ConsentementDecision;
import com.consulos.usager.consentement.TypeConsentement;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ConsentementDTO(
        UUID id,
        UUID usagerId,
        TypeConsentement typeConsentement,
        ConsentementDecision decision,
        OffsetDateTime consentementAt,
        UUID enregistreParUserId,
        ConsentementCanal canal,
        String commentaire,
        LocalDateTime createdAt
) {
}

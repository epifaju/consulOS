package com.consulos.usager.consentement.dto;

import com.consulos.usager.consentement.ConsentementCanal;
import com.consulos.usager.consentement.ConsentementDecision;
import com.consulos.usager.consentement.TypeConsentement;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record ConsentementCreateDTO(
        @NotNull TypeConsentement typeConsentement,
        @NotNull ConsentementDecision decision,
        OffsetDateTime consentementAt,
        ConsentementCanal canal,
        @Size(max = 2000) String commentaire
) {
}

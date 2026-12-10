package com.consulos.partners.exchange.dto;

import com.consulos.partners.exchange.Partner;
import com.consulos.partners.exchange.PartnerExchangeDirection;
import com.consulos.partners.exchange.PartnerExchangeStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record PartnerExchangeDTO(
        UUID id,
        UUID organisationId,
        UUID dossierId,
        Partner partner,
        PartnerExchangeDirection direction,
        String requestFingerprint,
        PartnerExchangeStatus status,
        String resultCode,
        String resultLabel,
        LocalDateTime createdAt,
        UUID createdBy
) {
}

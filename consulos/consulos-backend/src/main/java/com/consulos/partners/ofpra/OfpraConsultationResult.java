package com.consulos.partners.ofpra;

import com.consulos.partners.exchange.PartnerExchangeStatus;

public record OfpraConsultationResult(
        PartnerExchangeStatus status,
        String resultCode,
        String resultLabel
) {
}

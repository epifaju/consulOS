package com.consulos.partners.dgfip;

import com.consulos.partners.exchange.PartnerExchangeStatus;

public record DgfipConsultationResult(
        PartnerExchangeStatus status,
        String resultCode,
        String resultLabel
) {
}

package com.consulos.partners.ofpra;

import com.consulos.partners.exchange.PartnerExchangeStatus;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * Client stub OFPRA — aucune sortie réseau.
 */
public class StubOfpraClient implements OfpraClient {

    @Override
    public String providerName() {
        return "stub";
    }

    @Override
    public OfpraConsultationResult consult(UUID dossierId, UUID usagerId, String referenceExterne) {
        if (StringUtils.hasText(referenceExterne) && referenceExterne.trim().toUpperCase().startsWith("NF-")) {
            return new OfpraConsultationResult(
                    PartnerExchangeStatus.NOT_FOUND,
                    "STUB_NOT_FOUND",
                    "Stub OFPRA — référence introuvable"
            );
        }
        return new OfpraConsultationResult(
                PartnerExchangeStatus.FOUND,
                "STUB_OK",
                "Stub OFPRA — consultation simulée"
        );
    }
}

package com.consulos.partners.dgfip;

import com.consulos.partners.exchange.PartnerExchangeStatus;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * Client stub DGFiP — aucune sortie réseau.
 */
public class StubDgfipClient implements DgfipClient {

    @Override
    public String providerName() {
        return "stub";
    }

    @Override
    public DgfipConsultationResult consult(
            UUID dossierId,
            UUID usagerId,
            String identifiantFiscal,
            String periode
    ) {
        if (StringUtils.hasText(identifiantFiscal) && identifiantFiscal.trim().toUpperCase().startsWith("NF-")) {
            return new DgfipConsultationResult(
                    PartnerExchangeStatus.NOT_FOUND,
                    "STUB_NOT_FOUND",
                    "Stub DGFiP — identifiant introuvable"
            );
        }
        return new DgfipConsultationResult(
                PartnerExchangeStatus.FOUND,
                "STUB_OK",
                "Stub DGFiP — consultation simulée"
        );
    }
}

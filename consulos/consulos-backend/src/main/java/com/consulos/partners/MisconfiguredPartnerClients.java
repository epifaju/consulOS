package com.consulos.partners;

import com.consulos.common.BusinessException;
import com.consulos.partners.dgfip.DgfipClient;
import com.consulos.partners.dgfip.DgfipConsultationResult;
import com.consulos.partners.ofpra.OfpraClient;
import com.consulos.partners.ofpra.OfpraConsultationResult;
import org.springframework.http.HttpStatus;

import java.util.UUID;

final class MisconfiguredPartnerClients {

    private MisconfiguredPartnerClients() {
    }

    static OfpraClient ofpra() {
        return new OfpraClient() {
            @Override
            public String providerName() {
                return "misconfigured";
            }

            @Override
            public OfpraConsultationResult consult(UUID dossierId, UUID usagerId, String referenceExterne) {
                throw misconfigured("OFPRA");
            }
        };
    }

    static DgfipClient dgfip() {
        return new DgfipClient() {
            @Override
            public String providerName() {
                return "misconfigured";
            }

            @Override
            public DgfipConsultationResult consult(
                    UUID dossierId,
                    UUID usagerId,
                    String identifiantFiscal,
                    String periode
            ) {
                throw misconfigured("DGFIP");
            }
        };
    }

    private static BusinessException misconfigured(String partner) {
        return new BusinessException(
                "PARTNER_MISCONFIGURED",
                "Provider partenaires invalide pour " + partner + " (attendu: stub|http)",
                HttpStatus.SERVICE_UNAVAILABLE
        );
    }
}

package com.consulos.partners.dgfip;

import com.consulos.common.BusinessException;
import com.consulos.partners.PartnersProperties;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import org.springframework.http.HttpStatus;

import java.util.UUID;

/**
 * Connecteur HTTP DGFiP (façade). Exige PARTNERS_DGFIP_* ; pas d'appel réel en D1.
 */
public class HttpDgfipClient implements DgfipClient {

    private final PartnersProperties.PartnerEndpoint endpoint;

    public HttpDgfipClient(PartnersProperties properties) {
        this.endpoint = properties.getDgfip();
    }

    @Override
    public String providerName() {
        return "http";
    }

    @Override
    public DgfipConsultationResult consult(
            UUID dossierId,
            UUID usagerId,
            String identifiantFiscal,
            String periode
    ) {
        requireConfigured();
        return new DgfipConsultationResult(
                PartnerExchangeStatus.UNKNOWN,
                "HTTP_PENDING_INTEGRATION",
                "Connecteur HTTP DGFiP configuré — intégration réelle non activée"
        );
    }

    private void requireConfigured() {
        if (!endpoint.hasHttpCredentials()) {
            throw new BusinessException(
                    "PARTNER_MISCONFIGURED",
                    "Connecteur DGFiP HTTP non configuré (PARTNERS_DGFIP_*)",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }
    }
}

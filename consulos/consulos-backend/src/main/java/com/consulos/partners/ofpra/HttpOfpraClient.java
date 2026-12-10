package com.consulos.partners.ofpra;

import com.consulos.common.BusinessException;
import com.consulos.partners.PartnersProperties;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * Connecteur HTTP OFPRA (façade). Exige PARTNERS_OFPRA_* ; pas d'appel réel en D1.
 */
public class HttpOfpraClient implements OfpraClient {

    private final PartnersProperties.PartnerEndpoint endpoint;

    public HttpOfpraClient(PartnersProperties properties) {
        this.endpoint = properties.getOfpra();
    }

    @Override
    public String providerName() {
        return "http";
    }

    @Override
    public OfpraConsultationResult consult(UUID dossierId, UUID usagerId, String referenceExterne) {
        requireConfigured();
        String ref = StringUtils.hasText(referenceExterne) ? referenceExterne.trim() : "";
        return new OfpraConsultationResult(
                PartnerExchangeStatus.UNKNOWN,
                "HTTP_PENDING_INTEGRATION",
                "Connecteur HTTP OFPRA configuré — intégration réelle non activée" + (ref.isEmpty() ? "" : " (ref présente)")
        );
    }

    private void requireConfigured() {
        if (!endpoint.hasHttpCredentials()) {
            throw new BusinessException(
                    "PARTNER_MISCONFIGURED",
                    "Connecteur OFPRA HTTP non configuré (PARTNERS_OFPRA_*)",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }
    }
}

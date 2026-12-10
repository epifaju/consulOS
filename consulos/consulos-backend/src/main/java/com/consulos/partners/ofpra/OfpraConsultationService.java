package com.consulos.partners.ofpra;

import com.consulos.audit.Auditable;
import com.consulos.common.BusinessException;
import com.consulos.dossier.DossierEntity;
import com.consulos.partners.PartnersProperties;
import com.consulos.partners.exchange.Partner;
import com.consulos.partners.exchange.PartnerExchangeEntity;
import com.consulos.partners.exchange.PartnerExchangeService;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import com.consulos.partners.exchange.PartnerRequestFingerprint;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import com.consulos.partners.ofpra.dto.OfpraConsultationRequestDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class OfpraConsultationService {

    private final PartnersProperties partnersProperties;
    private final OfpraClient ofpraClient;
    private final PartnerExchangeService partnerExchangeService;

    @Transactional(noRollbackFor = BusinessException.class)
    @Auditable(action = "PARTNER_OFPRA_CONSULT", entiteType = "PARTNER_EXCHANGE")
    public PartnerExchangeDTO consult(OfpraConsultationRequestDTO request, UUID organisationId, UUID actorUserId) {
        if (!partnersProperties.getOfpra().isEnabled()) {
            throw new BusinessException(
                    "PARTNER_OFPRA_DISABLED",
                    "Consultation OFPRA désactivée",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }

        DossierEntity dossier = partnerExchangeService.requireDossier(request.dossierId(), organisationId);
        assertUsagerMatchesDossier(request.usagerId(), dossier, organisationId);

        String fingerprint = PartnerRequestFingerprint.of(
                Partner.OFPRA,
                request.dossierId(),
                request.usagerId(),
                request.referenceExterne()
        );

        PartnerExchangeEntity exchange = partnerExchangeService.createOutbound(
                organisationId,
                actorUserId,
                request.dossierId(),
                Partner.OFPRA,
                fingerprint
        );

        try {
            OfpraConsultationResult result = ofpraClient.consult(
                    request.dossierId(),
                    request.usagerId(),
                    request.referenceExterne()
            );
            return partnerExchangeService.complete(
                    exchange,
                    result.status(),
                    result.resultCode(),
                    result.resultLabel(),
                    actorUserId
            );
        } catch (BusinessException ex) {
            partnerExchangeService.fail(
                    exchange,
                    PartnerExchangeStatus.ERROR,
                    ex.getErrorCode(),
                    ex.getMessage(),
                    actorUserId
            );
            throw ex;
        } catch (RuntimeException ex) {
            partnerExchangeService.fail(
                    exchange,
                    PartnerExchangeStatus.ERROR,
                    "PARTNER_ERROR",
                    "Erreur technique OFPRA",
                    actorUserId
            );
            log.warn("Échec consultation OFPRA: exchangeId={} org={}", exchange.getId(), organisationId);
            throw new BusinessException(
                    "PARTNER_ERROR",
                    "Erreur technique lors de la consultation OFPRA",
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private void assertUsagerMatchesDossier(UUID usagerId, DossierEntity dossier, UUID organisationId) {
        if (usagerId == null) {
            return;
        }
        partnerExchangeService.requireUsager(usagerId, organisationId);
        if (!usagerId.equals(dossier.getUsagerId())) {
            throw new BusinessException(
                    "PARTNER_USAGER_MISMATCH",
                    "L'usager ne correspond pas au dossier",
                    HttpStatus.BAD_REQUEST
            );
        }
    }
}

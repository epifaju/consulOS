package com.consulos.partners.dgfip;

import com.consulos.audit.Auditable;
import com.consulos.common.BusinessException;
import com.consulos.dossier.DossierEntity;
import com.consulos.partners.PartnersProperties;
import com.consulos.partners.dgfip.dto.DgfipConsultationRequestDTO;
import com.consulos.partners.exchange.Partner;
import com.consulos.partners.exchange.PartnerExchangeEntity;
import com.consulos.partners.exchange.PartnerExchangeService;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import com.consulos.partners.exchange.PartnerRequestFingerprint;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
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
public class DgfipConsultationService {

    private final PartnersProperties partnersProperties;
    private final DgfipClient dgfipClient;
    private final PartnerExchangeService partnerExchangeService;

    @Transactional(noRollbackFor = BusinessException.class)
    @Auditable(action = "PARTNER_DGFIP_CONSULT", entiteType = "PARTNER_EXCHANGE")
    public PartnerExchangeDTO consult(DgfipConsultationRequestDTO request, UUID organisationId, UUID actorUserId) {
        if (!partnersProperties.getDgfip().isEnabled()) {
            throw new BusinessException(
                    "PARTNER_DGFIP_DISABLED",
                    "Consultation DGFiP désactivée",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }

        DossierEntity dossier = partnerExchangeService.requireDossier(request.dossierId(), organisationId);
        assertUsagerMatchesDossier(request.usagerId(), dossier, organisationId);

        String fingerprint = PartnerRequestFingerprint.of(
                Partner.DGFIP,
                request.dossierId(),
                request.usagerId(),
                request.identifiantFiscal(),
                request.periode()
        );

        PartnerExchangeEntity exchange = partnerExchangeService.createOutbound(
                organisationId,
                actorUserId,
                request.dossierId(),
                Partner.DGFIP,
                fingerprint
        );

        try {
            DgfipConsultationResult result = dgfipClient.consult(
                    request.dossierId(),
                    request.usagerId(),
                    request.identifiantFiscal(),
                    request.periode()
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
                    "Erreur technique DGFiP",
                    actorUserId
            );
            log.warn("Échec consultation DGFiP: exchangeId={} org={}", exchange.getId(), organisationId);
            throw new BusinessException(
                    "PARTNER_ERROR",
                    "Erreur technique lors de la consultation DGFiP",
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

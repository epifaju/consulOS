package com.consulos.partners.exchange;

import com.consulos.common.BusinessException;
import com.consulos.common.PageResponse;
import com.consulos.dossier.DossierEntity;
import com.consulos.dossier.DossierRepository;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class PartnerExchangeService {

    private final PartnerExchangeRepository partnerExchangeRepository;
    private final PartnerExchangeMapper partnerExchangeMapper;
    private final DossierRepository dossierRepository;
    private final UsagerRepository usagerRepository;

    @Transactional(readOnly = true)
    public PartnerExchangeDTO getById(UUID exchangeId, UUID organisationId) {
        return partnerExchangeMapper.toDto(loadExchange(exchangeId, organisationId));
    }

    @Transactional(readOnly = true)
    public PageResponse<PartnerExchangeDTO> listByDossier(UUID dossierId, UUID organisationId, Pageable pageable) {
        requireDossier(dossierId, organisationId);
        return PageResponse.from(
                partnerExchangeRepository
                        .findByOrganisationIdAndDossierIdOrderByCreatedAtDesc(organisationId, dossierId, pageable)
                        .map(partnerExchangeMapper::toDto)
        );
    }

    @Transactional
    public PartnerExchangeEntity createOutbound(
            UUID organisationId,
            UUID actorUserId,
            UUID dossierId,
            Partner partner,
            String requestFingerprint
    ) {
        PartnerExchangeEntity entity = new PartnerExchangeEntity();
        entity.setOrganisationId(organisationId);
        entity.setDossierId(dossierId);
        entity.setPartner(partner);
        entity.setDirection(PartnerExchangeDirection.OUTBOUND);
        entity.setRequestFingerprint(requestFingerprint);
        entity.setStatus(PartnerExchangeStatus.PENDING);
        entity.setCreatedBy(actorUserId);
        entity.setUpdatedBy(actorUserId);
        return partnerExchangeRepository.save(entity);
    }

    @Transactional
    public PartnerExchangeDTO complete(
            PartnerExchangeEntity entity,
            PartnerExchangeStatus status,
            String resultCode,
            String resultLabel,
            UUID actorUserId
    ) {
        entity.setStatus(status);
        entity.setResultCode(resultCode);
        entity.setResultLabel(resultLabel);
        entity.setUpdatedBy(actorUserId);
        PartnerExchangeEntity saved = partnerExchangeRepository.save(entity);
        log.info(
                "Échange partenaire complété: id={} partner={} status={} org={}",
                saved.getId(),
                saved.getPartner(),
                saved.getStatus(),
                saved.getOrganisationId()
        );
        return partnerExchangeMapper.toDto(saved);
    }

    @Transactional
    public PartnerExchangeDTO fail(
            PartnerExchangeEntity entity,
            PartnerExchangeStatus status,
            String resultCode,
            String resultLabel,
            UUID actorUserId
    ) {
        return complete(entity, status, resultCode, resultLabel, actorUserId);
    }

    public DossierEntity requireDossier(UUID dossierId, UUID organisationId) {
        return dossierRepository.findByIdAndOrganisationIdAndActifTrue(dossierId, organisationId)
                .orElseThrow(() -> new BusinessException(
                        "DOSSIER_NOT_FOUND",
                        "Dossier introuvable",
                        HttpStatus.NOT_FOUND
                ));
    }

    public UsagerEntity requireUsager(UUID usagerId, UUID organisationId) {
        UsagerEntity usager = usagerRepository.findById(usagerId)
                .orElseThrow(() -> new BusinessException(
                        "USAGER_NOT_FOUND",
                        "Usager introuvable",
                        HttpStatus.NOT_FOUND
                ));
        if (!organisationId.equals(usager.getOrganisationId()) || !Boolean.TRUE.equals(usager.getActif())) {
            throw new BusinessException(
                    "USAGER_NOT_FOUND",
                    "Usager introuvable",
                    HttpStatus.NOT_FOUND
            );
        }
        return usager;
    }

    private PartnerExchangeEntity loadExchange(UUID exchangeId, UUID organisationId) {
        return partnerExchangeRepository.findByIdAndOrganisationId(exchangeId, organisationId)
                .orElseThrow(() -> new BusinessException(
                        "PARTNER_EXCHANGE_NOT_FOUND",
                        "Échange partenaire introuvable",
                        HttpStatus.NOT_FOUND
                ));
    }
}

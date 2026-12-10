package com.consulos.usager.consentement;

import com.consulos.audit.Auditable;
import com.consulos.common.BusinessException;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import com.consulos.usager.consentement.dto.ConsentementCreateDTO;
import com.consulos.usager.consentement.dto.ConsentementDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UsagerConsentementService {

    private final UsagerRepository usagerRepository;
    private final UsagerConsentementRepository consentementRepository;
    private final UsagerConsentementMapper consentementMapper;

    @Transactional
    @Auditable(action = "USAGER_CONSENTEMENT_ENREGISTRE", entiteType = "USAGER_CONSENTEMENT")
    public ConsentementDTO enregistrer(
            UUID usagerId,
            ConsentementCreateDTO dto,
            UUID organisationId,
            UUID actorUserId
    ) {
        UsagerEntity usager = loadForOrganisation(usagerId, organisationId);
        assertNotAnonymised(usager);

        UsagerConsentementEntity entity = new UsagerConsentementEntity();
        entity.setOrganisationId(organisationId);
        entity.setUsagerId(usagerId);
        entity.setTypeConsentement(dto.typeConsentement());
        entity.setDecision(dto.decision());
        entity.setConsentementAt(dto.consentementAt() != null ? dto.consentementAt() : OffsetDateTime.now());
        entity.setCanal(dto.canal());
        entity.setCommentaire(dto.commentaire());
        entity.setCreatedBy(actorUserId);

        UsagerConsentementEntity saved = consentementRepository.save(entity);
        log.info(
                "Consentement enregistré: id={} usagerId={} type={} decision={} org={}",
                saved.getId(),
                usagerId,
                saved.getTypeConsentement(),
                saved.getDecision(),
                organisationId
        );
        return consentementMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ConsentementDTO> list(UUID usagerId, UUID organisationId) {
        loadForOrganisation(usagerId, organisationId);
        return consentementRepository
                .findByOrganisationIdAndUsagerIdOrderByConsentementAtDescCreatedAtDesc(organisationId, usagerId)
                .stream()
                .map(consentementMapper::toDto)
                .toList();
    }

    private UsagerEntity loadForOrganisation(UUID usagerId, UUID organisationId) {
        UsagerEntity entity = usagerRepository.findById(usagerId)
                .orElseThrow(() -> new BusinessException(
                        "USAGER_NOT_FOUND", "Usager introuvable", HttpStatus.NOT_FOUND));
        if (!organisationId.equals(entity.getOrganisationId())) {
            throw new BusinessException("USAGER_NOT_FOUND", "Usager introuvable", HttpStatus.NOT_FOUND);
        }
        return entity;
    }

    private static void assertNotAnonymised(UsagerEntity usager) {
        if (usager.getAnonymiseAt() != null) {
            throw new BusinessException(
                    "USAGER_ANONYMISE_IMMUTABLE",
                    "Usager anonymisé : modification interdite",
                    HttpStatus.CONFLICT
            );
        }
    }
}

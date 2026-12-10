package com.consulos.usager.rgpd.anonymisation;

import com.consulos.audit.Auditable;
import com.consulos.common.BusinessException;
import com.consulos.document.DocumentEntity;
import com.consulos.document.storage.MinioAfterCommitDeletionService;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationDTO;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationStatusDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UsagerAnonymisationService {

    static final String ANONYMISED_LABEL = "ANONYMISE";

    private final UsagerRepository usagerRepository;
    private final UsagerAnonymisationDocumentRepository documentRepository;
    private final UsagerAnonymisationConsentementScrubber consentementScrubber;
    private final UsagerAnonymisationDocumentVersionScrubber documentVersionScrubber;
    private final MinioAfterCommitDeletionService minioAfterCommitDeletionService;

    @Transactional
    @Auditable(action = "USAGER_RGPD_ANONYMISE")
    public UsagerAnonymisationDTO anonymiser(UUID usagerId, String motif, UUID organisationId, UUID actorUserId) {
        UsagerEntity usager = loadForOrganisation(usagerId, organisationId);

        if (usager.getAnonymiseAt() != null) {
            throw new BusinessException(
                    "USAGER_DEJA_ANONYMISE",
                    "Usager déjà anonymisé",
                    HttpStatus.CONFLICT
            );
        }

        OffsetDateTime now = OffsetDateTime.now();
        usager.setNom(ANONYMISED_LABEL);
        usager.setPrenom(ANONYMISED_LABEL);
        usager.setEmail(null);
        usager.setTelephone(null);
        usager.setAdresse(null);
        usager.setLieuNaissance(null);
        usager.setDateNaissance(null);
        usager.setNumeroDocument(null);
        usager.setMetadata(new HashMap<>());
        usager.setActif(false);
        usager.setAnonymiseAt(now);
        usager.setAnonymisePar(actorUserId);
        usager.setAnonymisationMotif(motif);

        consentementScrubber.scrubCommentaires(usagerId, organisationId);
        anonymiserDocuments(usagerId, organisationId);

        UsagerEntity saved = usagerRepository.save(usager);
        log.info("Usager anonymisé (RGPD): id={} org={}", saved.getId(), organisationId);

        return toAnonymisationDto(saved);
    }

    @Transactional(readOnly = true)
    public UsagerAnonymisationStatusDTO status(UUID usagerId, UUID organisationId) {
        UsagerEntity usager = loadForOrganisation(usagerId, organisationId);
        return toStatusDto(usager);
    }

    private void anonymiserDocuments(UUID usagerId, UUID organisationId) {
        List<DocumentEntity> documents = documentRepository.findAllByOrganisationAndUsager(organisationId, usagerId);
        List<String> minioKeysToDelete = new ArrayList<>();
        for (DocumentEntity document : documents) {
            boolean wasActive = Boolean.TRUE.equals(document.getActif());
            document.setNomOriginal(ANONYMISED_LABEL);
            document.setNomFichier(ANONYMISED_LABEL);
            document.setNotes(null);
            document.setActif(false);
            documentRepository.save(document);
            if (wasActive && StringUtils.hasText(document.getCheminStockage())) {
                minioKeysToDelete.add(document.getCheminStockage());
            }
        }
        minioKeysToDelete.addAll(documentVersionScrubber.scrubAndCollectStoragePaths(usagerId, organisationId));
        minioAfterCommitDeletionService.deleteAfterCommit(minioKeysToDelete);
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

    private UsagerAnonymisationDTO toAnonymisationDto(UsagerEntity usager) {
        boolean deja = usager.getAnonymiseAt() != null;
        return new UsagerAnonymisationDTO(
                usager.getId(),
                usager.getNumero(),
                usager.getAnonymiseAt(),
                usager.getAnonymisePar(),
                usager.getAnonymisationMotif(),
                deja
        );
    }

    private UsagerAnonymisationStatusDTO toStatusDto(UsagerEntity usager) {
        boolean deja = usager.getAnonymiseAt() != null;
        return new UsagerAnonymisationStatusDTO(
                usager.getId(),
                usager.getNumero(),
                usager.getAnonymiseAt(),
                usager.getAnonymisePar(),
                usager.getAnonymisationMotif(),
                deja
        );
    }
}

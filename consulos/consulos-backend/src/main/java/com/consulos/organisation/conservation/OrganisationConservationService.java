package com.consulos.organisation.conservation;

import com.consulos.common.PageResponse;
import com.consulos.document.DocumentEntity;
import com.consulos.organisation.conservation.dto.ConservationPolitiqueDTO;
import com.consulos.organisation.conservation.dto.ConservationPolitiqueUpdateDTO;
import com.consulos.organisation.conservation.dto.DocumentEcheanceDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrganisationConservationService {

    public static final int DUREE_MOIS_DEFAUT = 84;

    private final OrganisationConservationRepository conservationRepository;
    private final OrganisationConservationDocumentRepository documentRepository;
    private final OrganisationConservationMapper conservationMapper;

    @Transactional
    public List<ConservationPolitiqueDTO> list(UUID organisationId) {
        ensureDefaults(organisationId);
        return conservationRepository.findByOrganisationIdOrderByTypeDocumentAsc(organisationId).stream()
                .map(conservationMapper::toDto)
                .toList();
    }

    @Transactional
    public ConservationPolitiqueDTO upsert(
            TypeDocumentConservation typeDocument,
            ConservationPolitiqueUpdateDTO dto,
            UUID organisationId
    ) {
        ensureDefaults(organisationId);
        OrganisationConservationEntity entity = conservationRepository
                .findByOrganisationIdAndTypeDocument(organisationId, typeDocument)
                .orElseGet(() -> {
                    OrganisationConservationEntity created = new OrganisationConservationEntity();
                    created.setOrganisationId(organisationId);
                    created.setTypeDocument(typeDocument);
                    return created;
                });
        entity.setDureeMois(dto.dureeMois());
        entity.setActif(dto.actif());
        OrganisationConservationEntity saved = conservationRepository.save(entity);
        log.info(
                "Politique conservation mise à jour: org={} type={} dureeMois={} actif={}",
                organisationId,
                typeDocument,
                saved.getDureeMois(),
                saved.getActif()
        );
        return conservationMapper.toDto(saved);
    }

    /**
     * Signalement des documents échus selon la politique (aucune purge).
     */
    @Transactional
    public PageResponse<DocumentEcheanceDTO> echeances(UUID organisationId, Pageable pageable) {
        ensureDefaults(organisationId);

        Map<TypeDocumentConservation, OrganisationConservationEntity> politiques = new EnumMap<>(TypeDocumentConservation.class);
        for (OrganisationConservationEntity politique : conservationRepository.findByOrganisationIdOrderByTypeDocumentAsc(organisationId)) {
            politiques.put(politique.getTypeDocument(), politique);
        }

        OffsetDateTime now = OffsetDateTime.now();
        List<DocumentEcheanceDTO> echeus = new ArrayList<>();
        for (DocumentEntity document : documentRepository.findActiveByOrganisation(organisationId)) {
            TypeDocumentConservation type = resolveType(document.getTypeDocument());
            OrganisationConservationEntity politique = politiques.get(type);
            boolean politiqueActive = politique != null && Boolean.TRUE.equals(politique.getActif());
            int dureeMois = politiqueActive ? politique.getDureeMois() : DUREE_MOIS_DEFAUT;
            if (document.getCreatedAt() == null) {
                continue;
            }
            OffsetDateTime echeanceAt = document.getCreatedAt().plusMonths(dureeMois);
            if (echeanceAt.isAfter(now)) {
                continue;
            }
            echeus.add(new DocumentEcheanceDTO(
                    document.getId(),
                    document.getUsagerId(),
                    document.getDossierId(),
                    document.getTypeDocument(),
                    document.getNomOriginal(),
                    document.getCreatedAt(),
                    echeanceAt,
                    dureeMois,
                    politiqueActive
            ));
        }

        echeus.sort(Comparator.comparing(DocumentEcheanceDTO::echeanceAt));

        int start = (int) pageable.getOffset();
        if (start >= echeus.size()) {
            return PageResponse.from(new PageImpl<>(List.of(), pageable, echeus.size()));
        }
        int end = Math.min(start + pageable.getPageSize(), echeus.size());
        return PageResponse.from(new PageImpl<>(echeus.subList(start, end), pageable, echeus.size()));
    }

    private void ensureDefaults(UUID organisationId) {
        List<OrganisationConservationEntity> existing =
                conservationRepository.findByOrganisationIdOrderByTypeDocumentAsc(organisationId);
        Map<TypeDocumentConservation, OrganisationConservationEntity> byType = new EnumMap<>(TypeDocumentConservation.class);
        for (OrganisationConservationEntity entity : existing) {
            byType.put(entity.getTypeDocument(), entity);
        }
        for (TypeDocumentConservation type : TypeDocumentConservation.values()) {
            if (byType.containsKey(type)) {
                continue;
            }
            OrganisationConservationEntity created = new OrganisationConservationEntity();
            created.setOrganisationId(organisationId);
            created.setTypeDocument(type);
            created.setDureeMois(DUREE_MOIS_DEFAUT);
            created.setActif(true);
            conservationRepository.save(created);
        }
    }

    private static TypeDocumentConservation resolveType(String raw) {
        if (raw == null || raw.isBlank()) {
            return TypeDocumentConservation.AUTRE;
        }
        try {
            return TypeDocumentConservation.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return TypeDocumentConservation.AUTRE;
        }
    }
}

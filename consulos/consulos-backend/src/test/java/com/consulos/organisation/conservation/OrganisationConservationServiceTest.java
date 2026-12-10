package com.consulos.organisation.conservation;

import com.consulos.common.PageResponse;
import com.consulos.document.DocumentEntity;
import com.consulos.organisation.conservation.dto.ConservationPolitiqueDTO;
import com.consulos.organisation.conservation.dto.ConservationPolitiqueUpdateDTO;
import com.consulos.organisation.conservation.dto.DocumentEcheanceDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganisationConservationServiceTest {

    @Mock
    private OrganisationConservationRepository conservationRepository;
    @Mock
    private OrganisationConservationDocumentRepository documentRepository;
    @Mock
    private OrganisationConservationMapper conservationMapper;

    @InjectMocks
    private OrganisationConservationService service;

    private UUID organisationId;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
    }

    @Test
    void upsert_asAdmin_updatesPolitique() {
        OrganisationConservationEntity existing = politique(TypeDocumentConservation.PASSEPORT, 84, true);
        when(conservationRepository.findByOrganisationIdOrderByTypeDocumentAsc(organisationId))
                .thenReturn(allDefaults());
        when(conservationRepository.findByOrganisationIdAndTypeDocument(organisationId, TypeDocumentConservation.PASSEPORT))
                .thenReturn(Optional.of(existing));
        when(conservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(conservationMapper.toDto(any())).thenAnswer(inv -> {
            OrganisationConservationEntity e = inv.getArgument(0);
            return new ConservationPolitiqueDTO(
                    e.getId(), e.getTypeDocument(), e.getDureeMois(), e.getActif(), e.getUpdatedAt());
        });

        ConservationPolitiqueDTO result = service.upsert(
                TypeDocumentConservation.PASSEPORT,
                new ConservationPolitiqueUpdateDTO(36, true),
                organisationId
        );

        assertThat(result.dureeMois()).isEqualTo(36);
        assertThat(result.actif()).isTrue();
        assertThat(existing.getDureeMois()).isEqualTo(36);
    }

    @Test
    void list_seedsDefaultsWhenEmpty() {
        when(conservationRepository.findByOrganisationIdOrderByTypeDocumentAsc(organisationId))
                .thenReturn(new ArrayList<>())
                .thenReturn(allDefaults());
        when(conservationRepository.save(any())).thenAnswer(inv -> {
            OrganisationConservationEntity e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });
        when(conservationMapper.toDto(any())).thenAnswer(inv -> {
            OrganisationConservationEntity e = inv.getArgument(0);
            return new ConservationPolitiqueDTO(
                    e.getId(), e.getTypeDocument(), e.getDureeMois(), e.getActif(), null);
        });

        List<ConservationPolitiqueDTO> result = service.list(organisationId);

        ArgumentCaptor<OrganisationConservationEntity> captor =
                ArgumentCaptor.forClass(OrganisationConservationEntity.class);
        verify(conservationRepository, atLeastOnce()).save(captor.capture());
        assertThat(OrganisationConservationService.DUREE_MOIS_DEFAUT).isEqualTo(84);
        assertThat(captor.getAllValues())
                .extracting(OrganisationConservationEntity::getDureeMois)
                .containsOnly(84);
        assertThat(result).hasSize(TypeDocumentConservation.values().length);
    }

    @Test
    void echeances_returnsExpiredDocumentsWithoutDelete() {
        when(conservationRepository.findByOrganisationIdOrderByTypeDocumentAsc(organisationId))
                .thenReturn(allDefaults());

        DocumentEntity expired = new DocumentEntity();
        expired.setId(UUID.randomUUID());
        expired.setOrganisationId(organisationId);
        expired.setTypeDocument("PASSEPORT");
        expired.setNomOriginal("passeport.pdf");
        expired.setActif(true);
        expired.setCreatedAt(OffsetDateTime.now().minusMonths(90));

        DocumentEntity fresh = new DocumentEntity();
        fresh.setId(UUID.randomUUID());
        fresh.setOrganisationId(organisationId);
        fresh.setTypeDocument("CNI");
        fresh.setNomOriginal("cni.pdf");
        fresh.setActif(true);
        fresh.setCreatedAt(OffsetDateTime.now().minusMonths(1));

        when(documentRepository.findActiveByOrganisation(organisationId)).thenReturn(List.of(expired, fresh));

        PageResponse<DocumentEcheanceDTO> page = service.echeances(organisationId, PageRequest.of(0, 20));

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().documentId()).isEqualTo(expired.getId());
        assertThat(page.content().getFirst().dureeMoisAppliquee()).isEqualTo(84);
        verify(documentRepository, never()).delete(any());
        verify(documentRepository, never()).deleteById(any());
        verify(documentRepository, never()).save(any());
    }

    private OrganisationConservationEntity politique(
            TypeDocumentConservation type, int dureeMois, boolean actif
    ) {
        OrganisationConservationEntity entity = new OrganisationConservationEntity();
        entity.setId(UUID.randomUUID());
        entity.setOrganisationId(organisationId);
        entity.setTypeDocument(type);
        entity.setDureeMois(dureeMois);
        entity.setActif(actif);
        entity.setUpdatedAt(LocalDateTime.now());
        return entity;
    }

    private List<OrganisationConservationEntity> allDefaults() {
        List<OrganisationConservationEntity> list = new ArrayList<>();
        for (TypeDocumentConservation type : EnumSet.allOf(TypeDocumentConservation.class)) {
            list.add(politique(type, OrganisationConservationService.DUREE_MOIS_DEFAUT, true));
        }
        return list;
    }
}

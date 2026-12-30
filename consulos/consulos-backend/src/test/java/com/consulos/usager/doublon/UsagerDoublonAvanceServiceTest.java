package com.consulos.usager.doublon;

import com.consulos.usager.TypeUsager;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerMapper;
import com.consulos.usager.dto.DoublonGroupDTO;
import com.consulos.usager.dto.UsagerSummaryDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsagerDoublonAvanceServiceTest {

    private static final UUID ORG_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID EXCLUDE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID ZERO = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final LocalDate BIRTH = LocalDate.of(1990, 1, 1);

    @Mock
    private UsagerDoublonCandidateRepository candidateRepository;
    @Mock
    private UsagerMapper usagerMapper;
    @Mock
    private UsagerDoublonsProperties properties;

    @InjectMocks
    private UsagerDoublonAvanceService service;

    @BeforeEach
    void stubThreshold() {
        lenient().when(properties.getFuzzyThreshold()).thenReturn(0.85);
    }

    @Test
    void detecter_whenIncompleteCriteria_returnsEmpty() {
        assertThat(service.detecter(null, null, null, null, null, ORG_ID, null)).isEmpty();
        assertThat(service.detecter(" ", null, null, null, "  ", ORG_ID, null)).isEmpty();
        assertThat(service.detecter("Camara", null, null, null, null, ORG_ID, null)).isEmpty();
        verify(candidateRepository, never()).findExactNomDateNationalite(any(), any(), any(), any(), any());
    }

    @Test
    void detecter_exactMatch_returnsExactGroup() {
        UsagerEntity entity = entity("Camara", "Mamadou", "GNB-1", null);
        UsagerSummaryDTO summary = summary(entity.getId(), "Camara", "Mamadou");
        when(candidateRepository.findExactNomDateNationalite(ORG_ID, "Camara", BIRTH, "GNB", EXCLUDE_ID))
                .thenReturn(List.of(entity));
        when(candidateRepository.findByDateNaissanceAndNationalite(ORG_ID, BIRTH, "GNB", EXCLUDE_ID))
                .thenReturn(List.of(entity));
        when(candidateRepository.findFuzzyGuardCandidates(eq(ORG_ID), eq(BIRTH), eq("GNB"), eq(true), eq(true), eq(EXCLUDE_ID)))
                .thenReturn(List.of(entity));
        when(usagerMapper.toSummary(entity)).thenReturn(summary);

        List<DoublonGroupDTO> groups = service.detecter(
                "Camara", null, BIRTH, "GNB", null, ORG_ID, EXCLUDE_ID);

        assertThat(groups).hasSize(1);
        assertThat(groups.getFirst().motif()).isEqualTo("EXACT_NOM_DATE_NATIONALITE");
        assertThat(groups.getFirst().score()).isEqualTo(1.0);
        assertThat(groups.getFirst().similaires()).containsExactly(summary);
    }

    @Test
    void detecter_numeroDocument_normalizedMatch() {
        UsagerEntity entity = entity("Diallo", "Awa", "GNB-2", "AB-12 34");
        UsagerSummaryDTO summary = summary(entity.getId(), "Diallo", "Awa");
        when(candidateRepository.findByNormalizedNumeroDocument(ORG_ID, "ab1234", ZERO))
                .thenReturn(List.of(entity));
        when(usagerMapper.toSummary(entity)).thenReturn(summary);

        List<DoublonGroupDTO> groups = service.detecter(
                null, null, null, null, "AB-12 34", ORG_ID, null);

        assertThat(groups).hasSize(1);
        assertThat(groups.getFirst().motif()).isEqualTo("NUMERO_DOCUMENT");
        assertThat(groups.getFirst().score()).isEqualTo(1.0);
        assertThat(groups.getFirst().similaires()).containsExactly(summary);
        verify(candidateRepository, never()).findExactNomDateNationalite(any(), any(), any(), any(), any());
    }

    @Test
    void detecter_phonetic_sameDateNationaliteDifferentSpelling() {
        UsagerEntity entity = entity("Kamara", "Mamadou", "GNB-3", null);
        UsagerSummaryDTO summary = summary(entity.getId(), "Kamara", "Mamadou");
        when(candidateRepository.findExactNomDateNationalite(ORG_ID, "Camara", BIRTH, "GNB", ZERO))
                .thenReturn(List.of());
        when(candidateRepository.findByDateNaissanceAndNationalite(ORG_ID, BIRTH, "GNB", ZERO))
                .thenReturn(List.of(entity));
        when(candidateRepository.findFuzzyGuardCandidates(eq(ORG_ID), eq(BIRTH), eq("GNB"), eq(true), eq(true), eq(ZERO)))
                .thenReturn(List.of(entity));
        when(usagerMapper.toSummary(entity)).thenReturn(summary);

        List<DoublonGroupDTO> groups = service.detecter(
                "Camara", null, BIRTH, "GNB", null, ORG_ID, null);

        assertThat(groups).isNotEmpty();
        assertThat(groups.stream().map(DoublonGroupDTO::motif))
                .containsAnyOf("PHONETIQUE", "FUZZY");
        assertThat(groups.getFirst().similaires()).containsExactly(summary);
    }

    @Test
    void detecter_fuzzy_withDateGuard_aboveThreshold() {
        UsagerEntity entity = entity("Camarra", "Mamadou", "GNB-4", null);
        UsagerSummaryDTO summary = summary(entity.getId(), "Camarra", "Mamadou");
        when(candidateRepository.findFuzzyGuardCandidates(eq(ORG_ID), eq(BIRTH), eq(null), eq(true), eq(false), eq(ZERO)))
                .thenReturn(List.of(entity));
        when(usagerMapper.toSummary(entity)).thenReturn(summary);

        List<DoublonGroupDTO> groups = service.detecter(
                "Camara", "Mamadou", BIRTH, null, null, ORG_ID, null);

        assertThat(groups).hasSize(1);
        assertThat(groups.getFirst().motif()).isEqualTo("FUZZY");
        assertThat(groups.getFirst().score()).isGreaterThanOrEqualTo(0.85);
        assertThat(groups.getFirst().similaires()).containsExactly(summary);
        verify(candidateRepository, never()).findExactNomDateNationalite(any(), any(), any(), any(), any());
        verify(candidateRepository, never()).findByNormalizedNumeroDocument(any(), any(), any());
    }

    @Test
    void detecter_fuzzy_belowThreshold_returnsEmpty() {
        UsagerEntity entity = entity("Silva", "Joao", "GNB-5", null);
        when(candidateRepository.findFuzzyGuardCandidates(eq(ORG_ID), eq(BIRTH), eq(null), eq(true), eq(false), eq(ZERO)))
                .thenReturn(List.of(entity));

        List<DoublonGroupDTO> groups = service.detecter(
                "Camara", null, BIRTH, null, null, ORG_ID, null);

        assertThat(groups).isEmpty();
        verify(usagerMapper, never()).toSummary(any());
        verify(candidateRepository, never()).findExactNomDateNationalite(any(), any(), any(), any(), any());
    }

    @Test
    void detecter_exactClaimsBeforeFuzzy_noDuplicateUsager() {
        UsagerEntity entity = entity("Camara", "Mamadou", "GNB-6", null);
        UsagerSummaryDTO summary = summary(entity.getId(), "Camara", "Mamadou");
        when(candidateRepository.findExactNomDateNationalite(ORG_ID, "Camara", BIRTH, "GNB", ZERO))
                .thenReturn(List.of(entity));
        when(candidateRepository.findByDateNaissanceAndNationalite(ORG_ID, BIRTH, "GNB", ZERO))
                .thenReturn(List.of(entity));
        when(candidateRepository.findFuzzyGuardCandidates(any(), any(), any(), anyBoolean(), anyBoolean(), any()))
                .thenReturn(List.of(entity));
        when(usagerMapper.toSummary(entity)).thenReturn(summary);

        List<DoublonGroupDTO> groups = service.detecter(
                "Camara", "Mamadou", BIRTH, "GNB", null, ORG_ID, null);

        assertThat(groups).hasSize(1);
        assertThat(groups.getFirst().motif()).isEqualTo("EXACT_NOM_DATE_NATIONALITE");
        long similairesCount = groups.stream().mapToLong(g -> g.similaires().size()).sum();
        assertThat(similairesCount).isEqualTo(1);
    }

    @Test
    void detecter_fuzzy_withNationaliteGuard_nullDate_passesHasDateFalse() {
        UsagerEntity entity = entity("Camarra", "Mamadou", "GNB-7", null);
        UsagerSummaryDTO summary = summary(entity.getId(), "Camarra", "Mamadou");
        when(candidateRepository.findFuzzyGuardCandidates(eq(ORG_ID), eq(null), eq("GNB"), eq(false), eq(true), eq(ZERO)))
                .thenReturn(List.of(entity));
        when(usagerMapper.toSummary(entity)).thenReturn(summary);

        List<DoublonGroupDTO> groups = service.detecter(
                "Camara", "Mamadou", null, "GNB", null, ORG_ID, null);

        assertThat(groups).hasSize(1);
        assertThat(groups.getFirst().motif()).isEqualTo("FUZZY");
        assertThat(groups.getFirst().similaires()).containsExactly(summary);
        verify(candidateRepository).findFuzzyGuardCandidates(ORG_ID, null, "GNB", false, true, ZERO);
        verify(candidateRepository, never()).findExactNomDateNationalite(any(), any(), any(), any(), any());
    }

    private static UsagerEntity entity(String nom, String prenom, String numero, String numeroDocument) {
        UsagerEntity u = new UsagerEntity();
        u.setId(UUID.randomUUID());
        u.setOrganisationId(ORG_ID);
        u.setNumero(numero);
        u.setNom(nom);
        u.setPrenom(prenom);
        u.setDateNaissance(BIRTH);
        u.setNationalite("GNB");
        u.setNumeroDocument(numeroDocument);
        u.setActif(true);
        u.setTypeUsager(TypeUsager.DIASPORA);
        return u;
    }

    private static UsagerSummaryDTO summary(UUID id, String nom, String prenom) {
        return new UsagerSummaryDTO(
                id, "GNB-2026-00001", nom, prenom, "GNB", TypeUsager.DIASPORA, null, null, true);
    }
}

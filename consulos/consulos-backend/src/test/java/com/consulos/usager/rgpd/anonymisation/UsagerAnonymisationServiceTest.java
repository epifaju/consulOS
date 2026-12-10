package com.consulos.usager.rgpd.anonymisation;

import com.consulos.common.BusinessException;
import com.consulos.document.DocumentEntity;
import com.consulos.document.storage.MinioAfterCommitDeletionService;
import com.consulos.usager.TypeUsager;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationDTO;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationStatusDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsagerAnonymisationServiceTest {

    @Mock
    private UsagerRepository usagerRepository;
    @Mock
    private UsagerAnonymisationDocumentRepository documentRepository;
    @Mock
    private UsagerAnonymisationConsentementScrubber consentementScrubber;
    @Mock
    private UsagerAnonymisationDocumentVersionScrubber documentVersionScrubber;
    @Mock
    private MinioAfterCommitDeletionService minioAfterCommitDeletionService;

    @InjectMocks
    private UsagerAnonymisationService service;

    private UUID organisationId;
    private UUID otherOrganisationId;
    private UUID usagerId;
    private UUID actorUserId;
    private UsagerEntity usager;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
        otherOrganisationId = UUID.randomUUID();
        usagerId = UUID.randomUUID();
        actorUserId = UUID.randomUUID();

        usager = new UsagerEntity();
        usager.setId(usagerId);
        usager.setOrganisationId(organisationId);
        usager.setNumero("GNB-2026-00042");
        usager.setNom("Camara");
        usager.setPrenom("Mamadou");
        usager.setEmail("mamadou@email.com");
        usager.setTelephone("+33600000000");
        usager.setAdresse("Paris");
        usager.setLieuNaissance("Conakry");
        usager.setDateNaissance(LocalDate.of(1990, 5, 1));
        usager.setNumeroDocument("P123");
        usager.setNationalite("GNB");
        usager.setTypeUsager(TypeUsager.DIASPORA);
        usager.setMetadata(new HashMap<>(Map.of("source", "portal")));
        usager.setActif(true);
    }

    @Test
    void anonymiser_shouldClearPersonalDataAndSoftDeleteDocuments() {
        DocumentEntity activeDoc = new DocumentEntity();
        activeDoc.setId(UUID.randomUUID());
        activeDoc.setOrganisationId(organisationId);
        activeDoc.setUsagerId(usagerId);
        activeDoc.setNomOriginal("passeport.pdf");
        activeDoc.setNomFichier("passeport-stored.pdf");
        activeDoc.setNotes("copie");
        activeDoc.setActif(true);
        activeDoc.setCheminStockage("orgs/x/file.pdf");
        activeDoc.setTypeDocument("PASSEPORT");
        activeDoc.setMimeType("application/pdf");
        activeDoc.setTailleOctets(1024L);

        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));
        when(documentRepository.findAllByOrganisationAndUsager(organisationId, usagerId))
                .thenReturn(List.of(activeDoc));
        when(documentVersionScrubber.scrubAndCollectStoragePaths(usagerId, organisationId))
                .thenReturn(List.of("orgs/x/v1.pdf"));
        when(usagerRepository.save(any(UsagerEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UsagerAnonymisationDTO result = service.anonymiser(
                usagerId, "Demande écrite de l'intéressé", organisationId, actorUserId);

        assertThat(result.dejaAnonymise()).isTrue();
        assertThat(result.usagerId()).isEqualTo(usagerId);
        assertThat(result.numero()).isEqualTo("GNB-2026-00042");
        assertThat(result.motif()).isEqualTo("Demande écrite de l'intéressé");
        assertThat(result.anonymiseParUserId()).isEqualTo(actorUserId);
        assertThat(result.anonymiseAt()).isNotNull();

        assertThat(usager.getNom()).isEqualTo("ANONYMISE");
        assertThat(usager.getPrenom()).isEqualTo("ANONYMISE");
        assertThat(usager.getEmail()).isNull();
        assertThat(usager.getTelephone()).isNull();
        assertThat(usager.getAdresse()).isNull();
        assertThat(usager.getLieuNaissance()).isNull();
        assertThat(usager.getDateNaissance()).isNull();
        assertThat(usager.getNumeroDocument()).isNull();
        assertThat(usager.getMetadata()).isEmpty();
        assertThat(usager.getActif()).isFalse();
        assertThat(usager.getNationalite()).isEqualTo("GNB");
        assertThat(usager.getTypeUsager()).isEqualTo(TypeUsager.DIASPORA);

        assertThat(activeDoc.getNomOriginal()).isEqualTo("ANONYMISE");
        assertThat(activeDoc.getNomFichier()).isEqualTo("ANONYMISE");
        assertThat(activeDoc.getNotes()).isNull();
        assertThat(activeDoc.getActif()).isFalse();
        assertThat(activeDoc.getTypeDocument()).isEqualTo("PASSEPORT");
        verify(consentementScrubber).scrubCommentaires(usagerId, organisationId);
        verify(documentVersionScrubber).scrubAndCollectStoragePaths(usagerId, organisationId);
        verify(minioAfterCommitDeletionService).deleteAfterCommit(List.of("orgs/x/file.pdf", "orgs/x/v1.pdf"));
        verify(documentRepository).save(activeDoc);
    }

    @Test
    void anonymiser_whenAlreadyAnonymised_throws409() {
        usager.setAnonymiseAt(OffsetDateTime.now());
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> service.anonymiser(
                usagerId, "Motif suffisant pour anonymiser", organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("USAGER_DEJA_ANONYMISE");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                });

        verify(usagerRepository, never()).save(any());
        verify(documentRepository, never()).findAllByOrganisationAndUsager(any(), any());
        verify(consentementScrubber, never()).scrubCommentaires(any(), any());
    }

    @Test
    void anonymiser_crossTenant_throws404() {
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> service.anonymiser(
                usagerId, "Motif suffisant pour anonymiser", otherOrganisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("USAGER_NOT_FOUND");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                });
    }

    @Test
    void status_whenNotAnonymised_returnsDejaFalse() {
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        UsagerAnonymisationStatusDTO status = service.status(usagerId, organisationId);

        assertThat(status.dejaAnonymise()).isFalse();
        assertThat(status.anonymiseAt()).isNull();
        assertThat(status.motif()).isNull();
        assertThat(status.numero()).isEqualTo("GNB-2026-00042");
    }

    @Test
    void status_whenAnonymised_returnsMetadata() {
        OffsetDateTime at = OffsetDateTime.parse("2026-03-01T10:00:00Z");
        usager.setAnonymiseAt(at);
        usager.setAnonymisePar(actorUserId);
        usager.setAnonymisationMotif("Demande RGPD écrite");
        usager.setActif(false);
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        UsagerAnonymisationStatusDTO status = service.status(usagerId, organisationId);

        assertThat(status.dejaAnonymise()).isTrue();
        assertThat(status.anonymiseAt()).isEqualTo(at);
        assertThat(status.anonymiseParUserId()).isEqualTo(actorUserId);
        assertThat(status.motif()).isEqualTo("Demande RGPD écrite");
    }

    @Test
    void anonymiser_skipsMinioDeleteForAlreadyInactiveDocuments() {
        DocumentEntity inactive = new DocumentEntity();
        inactive.setId(UUID.randomUUID());
        inactive.setActif(false);
        inactive.setNomOriginal("old.pdf");
        inactive.setNomFichier("old-stored.pdf");
        inactive.setCheminStockage("orgs/x/old.pdf");

        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));
        when(documentRepository.findAllByOrganisationAndUsager(organisationId, usagerId))
                .thenReturn(List.of(inactive));
        when(documentVersionScrubber.scrubAndCollectStoragePaths(usagerId, organisationId))
                .thenReturn(List.of("orgs/x/old-version.pdf"));
        when(usagerRepository.save(any(UsagerEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        service.anonymiser(usagerId, "Demande écrite de l'intéressé", organisationId, actorUserId);

        ArgumentCaptor<DocumentEntity> captor = ArgumentCaptor.forClass(DocumentEntity.class);
        verify(documentRepository).save(captor.capture());
        assertThat(captor.getValue().getNomOriginal()).isEqualTo("ANONYMISE");
        assertThat(captor.getValue().getNomFichier()).isEqualTo("ANONYMISE");
        verify(consentementScrubber).scrubCommentaires(usagerId, organisationId);
        verify(documentVersionScrubber).scrubAndCollectStoragePaths(usagerId, organisationId);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> keysCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(minioAfterCommitDeletionService).deleteAfterCommit(keysCaptor.capture());
        assertThat(keysCaptor.getValue()).containsExactly("orgs/x/old-version.pdf");
    }
}

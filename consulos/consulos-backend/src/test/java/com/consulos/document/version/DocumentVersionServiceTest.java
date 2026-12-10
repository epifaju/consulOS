package com.consulos.document.version;

import com.consulos.common.BusinessException;
import com.consulos.document.DocumentEntity;
import com.consulos.document.DocumentMapper;
import com.consulos.document.DocumentRepository;
import com.consulos.document.MinioStorageService;
import com.consulos.document.dto.DocumentDTO;
import com.consulos.document.dto.DownloadUrlDTO;
import com.consulos.document.version.dto.DocumentVersionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentVersionServiceTest {

    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private DocumentVersionRepository documentVersionRepository;
    @Mock
    private MinioStorageService minioStorageService;

    private DocumentVersionService service;
    private UUID documentId;
    private UUID organisationId;
    private DocumentEntity document;

    @BeforeEach
    void setUp() {
        service = new DocumentVersionService(
                documentRepository,
                documentVersionRepository,
                new DocumentVersionMapper(),
                new DocumentMapper(),
                minioStorageService
        );
        documentId = UUID.randomUUID();
        organisationId = UUID.randomUUID();
        document = new DocumentEntity();
        document.setId(documentId);
        document.setOrganisationId(organisationId);
        document.setNomFichier("current.pdf");
        document.setNomOriginal("current.pdf");
        document.setMimeType("application/pdf");
        document.setTailleOctets(100L);
        document.setCheminStockage("orgs/" + organisationId + "/current.pdf");
        document.setVersion(3);
        document.setCreatedAt(OffsetDateTime.parse("2026-01-01T10:00:00Z"));
        document.setUpdatedAt(OffsetDateTime.parse("2026-02-01T10:00:00Z"));
        document.setCreatedBy(UUID.randomUUID());
        document.setActif(true);
    }

    @Test
    void listVersions_includesCurrentAndArchivedSortedDesc() {
        DocumentVersionEntity v1 = archived(1, "v1.pdf", "orgs/old/v1.pdf");
        DocumentVersionEntity v2 = archived(2, "v2.pdf", "orgs/old/v2.pdf");
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.of(document));
        when(documentVersionRepository.findByOrganisationIdAndDocumentIdOrderByVersionNumberDesc(
                organisationId, documentId))
                .thenReturn(List.of(v2, v1));

        List<DocumentVersionDTO> result = service.listVersions(documentId, organisationId);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).versionNumber()).isEqualTo(3);
        assertThat(result.get(0).isCurrent()).isTrue();
        assertThat(result.get(1).versionNumber()).isEqualTo(2);
        assertThat(result.get(1).isCurrent()).isFalse();
        assertThat(result.get(2).versionNumber()).isEqualTo(1);
    }

    @Test
    void listVersions_crossTenant_throws404() {
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listVersions(documentId, organisationId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("DOCUMENT_NOT_FOUND");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                });
    }

    @Test
    void getVersionDownloadUrl_current_usesHeadKey() {
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.of(document));
        when(minioStorageService.generatePresignedDownloadUrl(document.getCheminStockage()))
                .thenReturn("https://minio/current");

        DownloadUrlDTO dto = service.getVersionDownloadUrl(documentId, 3, organisationId);

        assertThat(dto.url()).isEqualTo("https://minio/current");
        assertThat(dto.expiresAt()).isAfter(OffsetDateTime.now());
        verify(documentVersionRepository, never())
                .findByOrganisationIdAndDocumentIdAndVersionNumber(any(), any(), any());
    }

    @Test
    void getVersionDownloadUrl_archived_usesVersionKey() {
        DocumentVersionEntity v1 = archived(1, "v1.pdf", "orgs/old/v1.pdf");
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.of(document));
        when(documentVersionRepository.findByOrganisationIdAndDocumentIdAndVersionNumber(
                organisationId, documentId, 1))
                .thenReturn(Optional.of(v1));
        when(minioStorageService.generatePresignedDownloadUrl("orgs/old/v1.pdf"))
                .thenReturn("https://minio/v1");

        DownloadUrlDTO dto = service.getVersionDownloadUrl(documentId, 1, organisationId);

        assertThat(dto.url()).isEqualTo("https://minio/v1");
    }

    @Test
    void getVersionDownloadUrl_missing_throws404() {
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.of(document));
        when(documentVersionRepository.findByOrganisationIdAndDocumentIdAndVersionNumber(
                organisationId, documentId, 9))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getVersionDownloadUrl(documentId, 9, organisationId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo("DOCUMENT_VERSION_NOT_FOUND"));
    }

    @Test
    void restoreVersion_archivesHeadAndBumps() {
        DocumentVersionEntity v1 = archived(1, "v1.pdf", "orgs/old/v1.pdf");
        v1.setNomFichier("v1-stored.pdf");
        v1.setMimeType("application/pdf");
        v1.setTailleOctets(50L);
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.of(document));
        when(documentVersionRepository.findByOrganisationIdAndDocumentIdAndVersionNumber(
                organisationId, documentId, 1))
                .thenReturn(Optional.of(v1));
        when(documentVersionRepository.save(any(DocumentVersionEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(documentRepository.save(any(DocumentEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentDTO dto = service.restoreVersion(documentId, 1, organisationId);

        assertThat(dto.version()).isEqualTo(4);
        assertThat(dto.nomOriginal()).isEqualTo("v1.pdf");
        assertThat(dto.tailleOctets()).isEqualTo(50L);

        ArgumentCaptor<DocumentVersionEntity> archiveCaptor = ArgumentCaptor.forClass(DocumentVersionEntity.class);
        verify(documentVersionRepository).save(archiveCaptor.capture());
        assertThat(archiveCaptor.getValue().getVersionNumber()).isEqualTo(3);
        assertThat(archiveCaptor.getValue().getCheminStockage()).isEqualTo("orgs/" + organisationId + "/current.pdf");
        assertThat(document.getCheminStockage()).isEqualTo("orgs/old/v1.pdf");
    }

    @Test
    void restoreVersion_whenAlreadyCurrent_throws409() {
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.of(document));

        assertThatThrownBy(() -> service.restoreVersion(documentId, 3, organisationId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("DOCUMENT_VERSION_ALREADY_CURRENT");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                });
        verify(documentVersionRepository, never()).save(any());
    }

    @Test
    void restoreVersion_missing_throws404() {
        when(documentRepository.findByIdAndOrganisationIdAndActifTrue(documentId, organisationId))
                .thenReturn(Optional.of(document));
        when(documentVersionRepository.findByOrganisationIdAndDocumentIdAndVersionNumber(
                organisationId, documentId, 1))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.restoreVersion(documentId, 1, organisationId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo("DOCUMENT_VERSION_NOT_FOUND"));
    }

    private DocumentVersionEntity archived(int number, String nomOriginal, String key) {
        DocumentVersionEntity entity = new DocumentVersionEntity();
        entity.setId(UUID.randomUUID());
        entity.setOrganisationId(organisationId);
        entity.setDocumentId(documentId);
        entity.setVersionNumber(number);
        entity.setNomFichier(nomOriginal);
        entity.setNomOriginal(nomOriginal);
        entity.setMimeType("application/pdf");
        entity.setTailleOctets(10L);
        entity.setCheminStockage(key);
        entity.setCreatedAt(OffsetDateTime.parse("2026-01-0" + number + "T10:00:00Z"));
        return entity;
    }
}

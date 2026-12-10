package com.consulos.document.version;

import com.consulos.common.BusinessException;
import com.consulos.document.Auditable;
import com.consulos.document.DocumentEntity;
import com.consulos.document.DocumentMapper;
import com.consulos.document.DocumentRepository;
import com.consulos.document.MinioStorageService;
import com.consulos.document.dto.DocumentDTO;
import com.consulos.document.dto.DownloadUrlDTO;
import com.consulos.document.version.dto.DocumentVersionDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentVersionService {

    private static final int PRESIGNED_EXPIRY_MINUTES = 15;

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final DocumentVersionMapper documentVersionMapper;
    private final DocumentMapper documentMapper;
    private final MinioStorageService minioStorageService;

    @Transactional(readOnly = true)
    public List<DocumentVersionDTO> listVersions(UUID documentId, UUID organisationId) {
        DocumentEntity document = requireActiveDocument(documentId, organisationId);
        List<DocumentVersionEntity> archived = documentVersionRepository
                .findByOrganisationIdAndDocumentIdOrderByVersionNumberDesc(organisationId, documentId);

        List<DocumentVersionDTO> versions = new ArrayList<>(archived.size() + 1);
        versions.add(documentVersionMapper.toCurrentDto(document));
        for (DocumentVersionEntity entity : archived) {
            versions.add(documentVersionMapper.toDto(entity, false));
        }
        versions.sort(Comparator.comparing(DocumentVersionDTO::versionNumber).reversed());
        return versions;
    }

    @Transactional(readOnly = true)
    public DownloadUrlDTO getVersionDownloadUrl(UUID documentId, int versionNumber, UUID organisationId) {
        DocumentEntity document = requireActiveDocument(documentId, organisationId);
        String objectKey = resolveCheminStockage(document, versionNumber, organisationId);
        String url = minioStorageService.generatePresignedDownloadUrl(objectKey);
        return new DownloadUrlDTO(url, OffsetDateTime.now().plusMinutes(PRESIGNED_EXPIRY_MINUTES));
    }

    @Transactional
    @Auditable(action = "RESTORE_DOCUMENT_VERSION")
    public DocumentDTO restoreVersion(UUID documentId, int versionNumber, UUID organisationId) {
        DocumentEntity document = requireActiveDocument(documentId, organisationId);
        int currentVersion = document.getVersion() == null ? 1 : document.getVersion();
        if (versionNumber == currentVersion) {
            throw new BusinessException(
                    "DOCUMENT_VERSION_ALREADY_CURRENT",
                    "Cette version est déjà la version courante",
                    HttpStatus.CONFLICT);
        }

        DocumentVersionEntity archived = documentVersionRepository
                .findByOrganisationIdAndDocumentIdAndVersionNumber(organisationId, documentId, versionNumber)
                .orElseThrow(() -> new BusinessException(
                        "DOCUMENT_VERSION_NOT_FOUND",
                        "Version de document introuvable",
                        HttpStatus.NOT_FOUND));

        if (StringUtils.hasText(document.getCheminStockage())) {
            documentVersionRepository.save(documentVersionMapper.archiveFromHead(document));
        }

        document.setNomFichier(archived.getNomFichier());
        document.setNomOriginal(archived.getNomOriginal());
        document.setMimeType(archived.getMimeType());
        document.setTailleOctets(archived.getTailleOctets());
        document.setCheminStockage(archived.getCheminStockage());
        document.setVersion(currentVersion + 1);

        DocumentEntity saved = documentRepository.save(document);
        log.info("Version document restaurée: documentId={} fromVersion={} newVersion={}",
                documentId, versionNumber, saved.getVersion());
        return documentMapper.toDto(saved);
    }

    private String resolveCheminStockage(DocumentEntity document, int versionNumber, UUID organisationId) {
        int currentVersion = document.getVersion() == null ? 1 : document.getVersion();
        if (versionNumber == currentVersion) {
            return document.getCheminStockage();
        }
        return documentVersionRepository
                .findByOrganisationIdAndDocumentIdAndVersionNumber(
                        organisationId, document.getId(), versionNumber)
                .map(DocumentVersionEntity::getCheminStockage)
                .orElseThrow(() -> new BusinessException(
                        "DOCUMENT_VERSION_NOT_FOUND",
                        "Version de document introuvable",
                        HttpStatus.NOT_FOUND));
    }

    private DocumentEntity requireActiveDocument(UUID documentId, UUID organisationId) {
        return documentRepository
                .findByIdAndOrganisationIdAndActifTrue(documentId, organisationId)
                .orElseThrow(() -> new BusinessException(
                        "DOCUMENT_NOT_FOUND",
                        "Document introuvable",
                        HttpStatus.NOT_FOUND));
    }
}

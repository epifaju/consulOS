package com.consulos.document.version;

import com.consulos.document.DocumentEntity;
import com.consulos.document.version.dto.DocumentVersionDTO;
import org.springframework.stereotype.Component;

@Component
public class DocumentVersionMapper {

    public DocumentVersionDTO toDto(DocumentVersionEntity entity, boolean isCurrent) {
        return new DocumentVersionDTO(
                entity.getDocumentId(),
                entity.getVersionNumber(),
                entity.getNomOriginal(),
                entity.getMimeType(),
                entity.getTailleOctets(),
                entity.getCreatedAt(),
                entity.getCreatedBy(),
                isCurrent
        );
    }

    public DocumentVersionDTO toCurrentDto(DocumentEntity document) {
        return new DocumentVersionDTO(
                document.getId(),
                document.getVersion() == null ? 1 : document.getVersion(),
                document.getNomOriginal(),
                document.getMimeType(),
                document.getTailleOctets(),
                document.getUpdatedAt() != null ? document.getUpdatedAt() : document.getCreatedAt(),
                document.getCreatedBy(),
                true
        );
    }

    public DocumentVersionEntity archiveFromHead(DocumentEntity document) {
        DocumentVersionEntity version = new DocumentVersionEntity();
        version.setOrganisationId(document.getOrganisationId());
        version.setDocumentId(document.getId());
        version.setVersionNumber(document.getVersion() == null ? 1 : document.getVersion());
        version.setNomFichier(document.getNomFichier());
        version.setNomOriginal(document.getNomOriginal());
        version.setMimeType(document.getMimeType());
        version.setTailleOctets(document.getTailleOctets());
        version.setCheminStockage(document.getCheminStockage());
        version.setCreatedAt(document.getUpdatedAt() != null ? document.getUpdatedAt() : document.getCreatedAt());
        version.setCreatedBy(document.getCreatedBy());
        return version;
    }
}

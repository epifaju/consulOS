package com.consulos.document.version;

import com.consulos.common.ApiResponse;
import com.consulos.document.DocumentSecurityUtils;
import com.consulos.document.dto.DocumentDTO;
import com.consulos.document.dto.DownloadUrlDTO;
import com.consulos.document.version.dto.DocumentVersionDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/documents/{id}/versions")
@RequiredArgsConstructor
public class DocumentVersionController {

    private final DocumentVersionService documentVersionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    public ApiResponse<List<DocumentVersionDTO>> list(@PathVariable UUID id) {
        UUID organisationId = DocumentSecurityUtils.getOrganisationId();
        return ApiResponse.ok(documentVersionService.listVersions(id, organisationId));
    }

    @GetMapping("/{versionNumber}/download-url")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','CAISSIER','ADMIN')")
    public ApiResponse<DownloadUrlDTO> downloadUrl(
            @PathVariable UUID id,
            @PathVariable int versionNumber
    ) {
        UUID organisationId = DocumentSecurityUtils.getOrganisationId();
        return ApiResponse.ok(documentVersionService.getVersionDownloadUrl(id, versionNumber, organisationId));
    }

    @PostMapping("/{versionNumber}/restore")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    public ApiResponse<DocumentDTO> restore(
            @PathVariable UUID id,
            @PathVariable int versionNumber
    ) {
        UUID organisationId = DocumentSecurityUtils.getOrganisationId();
        return ApiResponse.ok(documentVersionService.restoreVersion(id, versionNumber, organisationId));
    }
}

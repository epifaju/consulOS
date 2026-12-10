package com.consulos.audit.retention;

import com.consulos.audit.retention.dto.AuditRetentionPurgeRequestDTO;
import com.consulos.audit.retention.dto.AuditRetentionPurgeResultDTO;
import com.consulos.audit.retention.dto.AuditRetentionRunDTO;
import com.consulos.audit.retention.dto.AuditRetentionSettingsDTO;
import com.consulos.audit.retention.dto.AuditRetentionUpdateRequestDTO;
import com.consulos.common.ApiResponse;
import com.consulos.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Audit — rétention", description = "Paramètres de rétention et purge des journaux d'audit")
@RestController
@RequestMapping("/organisations/me/audit-retention")
@RequiredArgsConstructor
public class AuditRetentionController {

    private final AuditRetentionService auditRetentionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISEUR')")
    @Operation(summary = "Lire la durée de rétention audit de l'organisation courante")
    public ApiResponse<AuditRetentionSettingsDTO> getSettings() {
        UUID organisationId = AuditRetentionSecurityUtils.getOrganisationId();
        return ApiResponse.ok(auditRetentionService.getSettings(organisationId));
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Mettre à jour la durée de rétention audit (1–30 ans)")
    public ApiResponse<AuditRetentionSettingsDTO> updateSettings(
            @Valid @RequestBody AuditRetentionUpdateRequestDTO body
    ) {
        UUID organisationId = AuditRetentionSecurityUtils.getOrganisationId();
        UUID userId = AuditRetentionSecurityUtils.getUserId();
        return ApiResponse.ok(auditRetentionService.updateSettings(
                organisationId, body.retentionYears(), userId
        ));
    }

    @PostMapping("/purge")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lancer une purge (ou dry-run) des journaux d'audit expirés")
    public ApiResponse<AuditRetentionPurgeResultDTO> purge(
            @RequestBody(required = false) AuditRetentionPurgeRequestDTO body
    ) {
        UUID organisationId = AuditRetentionSecurityUtils.getOrganisationId();
        UUID userId = AuditRetentionSecurityUtils.getUserId();
        boolean dryRun = body != null && Boolean.TRUE.equals(body.dryRun());
        return ApiResponse.ok(auditRetentionService.purge(
                organisationId, dryRun, AuditRetentionTrigger.ADMIN, userId
        ));
    }

    @GetMapping("/runs")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Historique paginé des exécutions de rétention audit")
    public ApiResponse<PageResponse<AuditRetentionRunDTO>> listRuns(
            @PageableDefault(size = 20, sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        UUID organisationId = AuditRetentionSecurityUtils.getOrganisationId();
        return ApiResponse.ok(auditRetentionService.listRuns(organisationId, pageable));
    }
}

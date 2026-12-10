package com.consulos.fileattente;

import com.consulos.common.ApiResponse;
import com.consulos.fileattente.dto.FileTicketCreateDTO;
import com.consulos.fileattente.dto.FileTicketDTO;
import com.consulos.fileattente.dto.FileTicketPrioriteUpdateDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Tag(name = "File d'attente", description = "File d'attente électronique guichet")
@RestController
@RequestMapping("/file-attente")
@RequiredArgsConstructor
public class FileAttenteController {

    private final FileAttenteService fileAttenteService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ACCUEIL','AGENT','SUPERVISEUR','ADMIN')")
    @Operation(summary = "Lister la file du jour (ou d'une date)")
    public ApiResponse<List<FileTicketDTO>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) FileTicketStatut statut
    ) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        return ApiResponse.ok(fileAttenteService.list(organisationId, date, statut));
    }

    @PostMapping("/tickets")
    @PreAuthorize("hasAnyRole('ACCUEIL','ADMIN')")
    @Operation(summary = "Créer un ticket")
    public ApiResponse<FileTicketDTO> create(@Valid @RequestBody FileTicketCreateDTO body) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        UUID actorUserId = FileAttenteSecurityUtils.getUserId();
        return ApiResponse.ok(fileAttenteService.create(body, organisationId, actorUserId));
    }

    @PostMapping("/tickets/{id}/appeler")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @Operation(summary = "Appeler un ticket")
    public ApiResponse<FileTicketDTO> appeler(@PathVariable UUID id) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        UUID actorUserId = FileAttenteSecurityUtils.getUserId();
        return ApiResponse.ok(fileAttenteService.appeler(id, organisationId, actorUserId));
    }

    @PostMapping("/tickets/{id}/prendre")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @Operation(summary = "Prendre en charge un ticket (EN_SERVICE)")
    public ApiResponse<FileTicketDTO> prendre(@PathVariable UUID id) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        UUID actorUserId = FileAttenteSecurityUtils.getUserId();
        return ApiResponse.ok(fileAttenteService.prendre(id, organisationId, actorUserId));
    }

    @PostMapping("/tickets/{id}/terminer")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @Operation(summary = "Terminer un ticket")
    public ApiResponse<FileTicketDTO> terminer(@PathVariable UUID id) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        UUID actorUserId = FileAttenteSecurityUtils.getUserId();
        return ApiResponse.ok(fileAttenteService.terminer(id, organisationId, actorUserId));
    }

    @PostMapping("/tickets/{id}/annuler")
    @PreAuthorize("hasAnyRole('ACCUEIL','ADMIN')")
    @Operation(summary = "Annuler un ticket")
    public ApiResponse<FileTicketDTO> annuler(@PathVariable UUID id) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        UUID actorUserId = FileAttenteSecurityUtils.getUserId();
        return ApiResponse.ok(fileAttenteService.annuler(id, organisationId, actorUserId));
    }

    @PostMapping("/tickets/{id}/no-show")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @Operation(summary = "Marquer un ticket no-show")
    public ApiResponse<FileTicketDTO> noShow(@PathVariable UUID id) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        UUID actorUserId = FileAttenteSecurityUtils.getUserId();
        return ApiResponse.ok(fileAttenteService.noShow(id, organisationId, actorUserId));
    }

    @PatchMapping("/tickets/{id}/priorite")
    @PreAuthorize("hasAnyRole('SUPERVISEUR','ADMIN')")
    @Operation(summary = "Mettre à jour la priorité d'un ticket")
    public ApiResponse<FileTicketDTO> updatePriorite(
            @PathVariable UUID id,
            @Valid @RequestBody FileTicketPrioriteUpdateDTO body
    ) {
        UUID organisationId = FileAttenteSecurityUtils.getOrganisationId();
        UUID actorUserId = FileAttenteSecurityUtils.getUserId();
        return ApiResponse.ok(fileAttenteService.updatePriorite(id, body, organisationId, actorUserId));
    }
}

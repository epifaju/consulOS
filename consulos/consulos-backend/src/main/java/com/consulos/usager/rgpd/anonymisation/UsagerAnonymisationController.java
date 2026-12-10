package com.consulos.usager.rgpd.anonymisation;

import com.consulos.common.ApiResponse;
import com.consulos.usager.UsagerSecurityUtils;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationDTO;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationRequestDTO;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationStatusDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Usagers — RGPD anonymisation", description = "Droit à l'oubli (anonymisation usager)")
@RestController
@RequestMapping("/usagers")
@RequiredArgsConstructor
public class UsagerAnonymisationController {

    private final UsagerAnonymisationService anonymisationService;

    @PostMapping("/{id}/anonymiser")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Anonymiser un usager (droit à l'oubli RGPD)")
    public ApiResponse<UsagerAnonymisationDTO> anonymiser(
            @PathVariable UUID id,
            @Valid @RequestBody UsagerAnonymisationRequestDTO body
    ) {
        UUID organisationId = UsagerSecurityUtils.getOrganisationId();
        UUID actorUserId = UsagerSecurityUtils.getUserId();
        return ApiResponse.ok(anonymisationService.anonymiser(id, body.motif(), organisationId, actorUserId));
    }

    @GetMapping("/{id}/anonymisation")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISEUR')")
    @Operation(summary = "Statut d'anonymisation RGPD d'un usager")
    public ApiResponse<UsagerAnonymisationStatusDTO> status(@PathVariable UUID id) {
        UUID organisationId = UsagerSecurityUtils.getOrganisationId();
        return ApiResponse.ok(anonymisationService.status(id, organisationId));
    }
}

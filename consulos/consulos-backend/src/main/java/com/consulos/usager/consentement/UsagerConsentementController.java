package com.consulos.usager.consentement;

import com.consulos.common.ApiResponse;
import com.consulos.usager.UsagerSecurityUtils;
import com.consulos.usager.consentement.dto.ConsentementCreateDTO;
import com.consulos.usager.consentement.dto.ConsentementDTO;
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

import java.util.List;
import java.util.UUID;

@Tag(name = "Usagers — Consentements", description = "Consentements traçables (append-only)")
@RestController
@RequestMapping("/usagers")
@RequiredArgsConstructor
public class UsagerConsentementController {

    private final UsagerConsentementService consentementService;

    @PostMapping("/{id}/consentements")
    @PreAuthorize("hasAnyRole('ACCUEIL','AGENT','ADMIN')")
    @Operation(summary = "Enregistrer un consentement usager (append-only)")
    public ApiResponse<ConsentementDTO> enregistrer(
            @PathVariable UUID id,
            @Valid @RequestBody ConsentementCreateDTO body
    ) {
        UUID organisationId = UsagerSecurityUtils.getOrganisationId();
        UUID actorUserId = UsagerSecurityUtils.getUserId();
        return ApiResponse.ok(consentementService.enregistrer(id, body, organisationId, actorUserId));
    }

    @GetMapping("/{id}/consentements")
    @PreAuthorize("hasAnyRole('ACCUEIL','AGENT','ADMIN','SUPERVISEUR')")
    @Operation(summary = "Lister les consentements d'un usager")
    public ApiResponse<List<ConsentementDTO>> list(@PathVariable UUID id) {
        UUID organisationId = UsagerSecurityUtils.getOrganisationId();
        return ApiResponse.ok(consentementService.list(id, organisationId));
    }
}

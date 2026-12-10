package com.consulos.usager.doublon;

import com.consulos.common.ApiResponse;
import com.consulos.usager.UsagerSecurityUtils;
import com.consulos.usager.doublon.dto.UsagerDoublonSearchRequest;
import com.consulos.usager.dto.DoublonGroupDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Usagers — Doublons", description = "Détection avancée de doublons (POST body, sans PII en query)")
@RestController
@RequestMapping("/usagers/doublons")
@RequiredArgsConstructor
public class UsagerDoublonSearchController {

    private final UsagerDoublonAvanceService usagerDoublonAvanceService;

    @PostMapping("/search")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @Operation(summary = "Rechercher des doublons usagers (body JSON)")
    public ApiResponse<List<DoublonGroupDTO>> search(@RequestBody UsagerDoublonSearchRequest body) {
        UUID organisationId = UsagerSecurityUtils.getOrganisationId();
        UsagerDoublonSearchRequest criteria = body != null
                ? body
                : new UsagerDoublonSearchRequest(null, null, null, null, null, null);
        return ApiResponse.ok(usagerDoublonAvanceService.detecter(
                criteria.nom(),
                criteria.prenom(),
                criteria.dateNaissance(),
                criteria.nationalite(),
                criteria.numeroDocument(),
                organisationId,
                criteria.excludeId()
        ));
    }
}

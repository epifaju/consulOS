package com.consulos.organisation.conservation;

import com.consulos.common.ApiResponse;
import com.consulos.common.PageResponse;
import com.consulos.organisation.conservation.dto.ConservationPolitiqueDTO;
import com.consulos.organisation.conservation.dto.ConservationPolitiqueUpdateDTO;
import com.consulos.organisation.conservation.dto.DocumentEcheanceDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Organisation — Conservation documentaire", description = "Politiques de rétention et échéances")
@RestController
@RequestMapping("/organisations/me/conservation-documentaire")
@RequiredArgsConstructor
public class OrganisationConservationController {

    private final OrganisationConservationService conservationService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPERVISEUR','ADMIN')")
    @Operation(summary = "Lister les politiques de conservation documentaire")
    public ApiResponse<List<ConservationPolitiqueDTO>> list() {
        UUID organisationId = OrganisationConservationSecurityUtils.getOrganisationId();
        return ApiResponse.ok(conservationService.list(organisationId));
    }

    @PutMapping("/{typeDocument}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Créer ou mettre à jour une politique de conservation")
    public ApiResponse<ConservationPolitiqueDTO> upsert(
            @PathVariable TypeDocumentConservation typeDocument,
            @Valid @RequestBody ConservationPolitiqueUpdateDTO body
    ) {
        UUID organisationId = OrganisationConservationSecurityUtils.getOrganisationId();
        return ApiResponse.ok(conservationService.upsert(typeDocument, body, organisationId));
    }

    @GetMapping("/echeances")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Signaler les documents échus (sans purge)")
    public ApiResponse<PageResponse<DocumentEcheanceDTO>> echeances(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        UUID organisationId = OrganisationConservationSecurityUtils.getOrganisationId();
        return ApiResponse.ok(conservationService.echeances(organisationId, pageable));
    }
}

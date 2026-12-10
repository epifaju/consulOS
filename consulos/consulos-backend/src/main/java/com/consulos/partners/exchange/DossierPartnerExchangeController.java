package com.consulos.partners.exchange;

import com.consulos.common.ApiResponse;
import com.consulos.common.PageResponse;
import com.consulos.partners.PartnersSecurityUtils;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Échanges partenaires", description = "Échanges partenaires par dossier")
@RestController
@RequestMapping("/dossiers")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class DossierPartnerExchangeController {

    private final PartnerExchangeService partnerExchangeService;

    @GetMapping("/{dossierId}/partner-exchanges")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    @Operation(summary = "Lister les échanges partenaires d'un dossier")
    public ApiResponse<PageResponse<PartnerExchangeDTO>> listByDossier(
            @PathVariable UUID dossierId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ApiResponse.ok(partnerExchangeService.listByDossier(
                dossierId,
                PartnersSecurityUtils.getOrganisationId(),
                pageable
        ));
    }
}

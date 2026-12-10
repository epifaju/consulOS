package com.consulos.partners.exchange;

import com.consulos.common.ApiResponse;
import com.consulos.partners.PartnersSecurityUtils;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Échanges partenaires", description = "Journal des consultations OFPRA / DGFiP")
@RestController
@RequestMapping("/partners/exchanges")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class PartnerExchangeController {

    private final PartnerExchangeService partnerExchangeService;

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    @Operation(summary = "Détail d'un échange partenaire")
    public ApiResponse<PartnerExchangeDTO> getById(@PathVariable UUID id) {
        return ApiResponse.ok(partnerExchangeService.getById(id, PartnersSecurityUtils.getOrganisationId()));
    }
}

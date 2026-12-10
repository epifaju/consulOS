package com.consulos.partners.dgfip;

import com.consulos.common.ApiResponse;
import com.consulos.partners.PartnersSecurityUtils;
import com.consulos.partners.dgfip.dto.DgfipConsultationRequestDTO;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Partenaires DGFiP", description = "Consultation façades DGFiP")
@RestController
@RequestMapping("/partners/dgfip")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class DgfipConsultationController {

    private final DgfipConsultationService dgfipConsultationService;

    @PostMapping("/consultations")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    @Operation(summary = "Lancer une consultation DGFiP (manuel, sans transition dossier)")
    public ApiResponse<PartnerExchangeDTO> consult(@Valid @RequestBody DgfipConsultationRequestDTO body) {
        return ApiResponse.ok(dgfipConsultationService.consult(
                body,
                PartnersSecurityUtils.getOrganisationId(),
                PartnersSecurityUtils.getUserId()
        ));
    }
}

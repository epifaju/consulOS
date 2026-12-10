package com.consulos.partners.ofpra;

import com.consulos.common.ApiResponse;
import com.consulos.partners.PartnersSecurityUtils;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import com.consulos.partners.ofpra.dto.OfpraConsultationRequestDTO;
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

@Tag(name = "Partenaires OFPRA", description = "Consultation façades OFPRA")
@RestController
@RequestMapping("/partners/ofpra")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class OfpraConsultationController {

    private final OfpraConsultationService ofpraConsultationService;

    @PostMapping("/consultations")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    @Operation(summary = "Lancer une consultation OFPRA (manuel, sans transition dossier)")
    public ApiResponse<PartnerExchangeDTO> consult(@Valid @RequestBody OfpraConsultationRequestDTO body) {
        return ApiResponse.ok(ofpraConsultationService.consult(
                body,
                PartnersSecurityUtils.getOrganisationId(),
                PartnersSecurityUtils.getUserId()
        ));
    }
}

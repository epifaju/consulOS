package com.consulos.partners;

import com.consulos.common.ApiResponse;
import com.consulos.partners.dto.PartnersStatusDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/partners")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class PartnersStatusController {

    private final PartnersProperties partnersProperties;

    @GetMapping("/status")
    @PreAuthorize("hasAnyRole('SUPERVISEUR','ADMIN')")
    public ApiResponse<PartnersStatusDTO> status() {
        String provider = partnersProperties.getProvider() != null && !partnersProperties.getProvider().isBlank()
                ? partnersProperties.getProvider()
                : "stub";
        return ApiResponse.ok(new PartnersStatusDTO(
                partnersProperties.isEnabled(),
                provider,
                new PartnersStatusDTO.PartnerFlagDTO(partnersProperties.getOfpra().isEnabled()),
                new PartnersStatusDTO.PartnerFlagDTO(partnersProperties.getDgfip().isEnabled())
        ));
    }
}

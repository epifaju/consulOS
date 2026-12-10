package com.consulos.partners.dto;

public record PartnersStatusDTO(
        boolean enabled,
        String provider,
        PartnerFlagDTO ofpra,
        PartnerFlagDTO dgfip
) {
    public record PartnerFlagDTO(boolean enabled) {
    }
}

package com.consulos.usager.doublon.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Corps JSON pour {@code POST /usagers/doublons/search} (évite {@code numeroDocument} en query string).
 */
public record UsagerDoublonSearchRequest(
        String nom,
        String prenom,
        LocalDate dateNaissance,
        String nationalite,
        String numeroDocument,
        UUID excludeId
) {
}

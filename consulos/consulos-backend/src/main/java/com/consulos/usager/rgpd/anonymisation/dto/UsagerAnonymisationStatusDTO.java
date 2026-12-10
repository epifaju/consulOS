package com.consulos.usager.rgpd.anonymisation.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UsagerAnonymisationStatusDTO(
        UUID usagerId,
        String numero,
        OffsetDateTime anonymiseAt,
        UUID anonymiseParUserId,
        String motif,
        boolean dejaAnonymise
) {
}

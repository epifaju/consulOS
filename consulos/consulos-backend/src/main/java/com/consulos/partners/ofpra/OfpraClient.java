package com.consulos.partners.ofpra;

import java.util.UUID;

public interface OfpraClient {

    String providerName();

    OfpraConsultationResult consult(UUID dossierId, UUID usagerId, String referenceExterne);
}

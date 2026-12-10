package com.consulos.partners.dgfip;

import java.util.UUID;

public interface DgfipClient {

    String providerName();

    DgfipConsultationResult consult(UUID dossierId, UUID usagerId, String identifiantFiscal, String periode);
}

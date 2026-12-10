package com.consulos.partners.dgfip;

import com.consulos.partners.exchange.PartnerExchangeStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StubDgfipClientTest {

    private final StubDgfipClient client = new StubDgfipClient();

    @Test
    void consult_default_returnsFound() {
        DgfipConsultationResult result = client.consult(UUID.randomUUID(), UUID.randomUUID(), "12 34", "2024");
        assertThat(result.status()).isEqualTo(PartnerExchangeStatus.FOUND);
        assertThat(result.resultCode()).isEqualTo("STUB_OK");
        assertThat(client.providerName()).isEqualTo("stub");
    }

    @Test
    void consult_nfPrefix_returnsNotFound() {
        DgfipConsultationResult result = client.consult(UUID.randomUUID(), UUID.randomUUID(), "NF-999", null);
        assertThat(result.status()).isEqualTo(PartnerExchangeStatus.NOT_FOUND);
    }
}

package com.consulos.partners.ofpra;

import com.consulos.partners.exchange.PartnerExchangeStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StubOfpraClientTest {

    private final StubOfpraClient client = new StubOfpraClient();

    @Test
    void consult_default_returnsFound() {
        OfpraConsultationResult result = client.consult(UUID.randomUUID(), UUID.randomUUID(), "REF-1");
        assertThat(result.status()).isEqualTo(PartnerExchangeStatus.FOUND);
        assertThat(result.resultCode()).isEqualTo("STUB_OK");
        assertThat(client.providerName()).isEqualTo("stub");
    }

    @Test
    void consult_nfPrefix_returnsNotFound() {
        OfpraConsultationResult result = client.consult(UUID.randomUUID(), UUID.randomUUID(), "NF-123");
        assertThat(result.status()).isEqualTo(PartnerExchangeStatus.NOT_FOUND);
        assertThat(result.resultCode()).isEqualTo("STUB_NOT_FOUND");
    }
}

package com.consulos.partners.ofpra;

import com.consulos.common.BusinessException;
import com.consulos.partners.PartnersProperties;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpOfpraClientTest {

    @Test
    void consult_withoutCredentials_throwsMisconfigured() {
        PartnersProperties properties = new PartnersProperties();
        HttpOfpraClient client = new HttpOfpraClient(properties);

        assertThatThrownBy(() -> client.consult(UUID.randomUUID(), UUID.randomUUID(), "R1"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("PARTNER_MISCONFIGURED");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });
    }

    @Test
    void consult_withCredentials_returnsUnknown() {
        PartnersProperties properties = new PartnersProperties();
        properties.getOfpra().setBaseUrl("https://ofpra.example");
        properties.getOfpra().setApiKey("secret");
        HttpOfpraClient client = new HttpOfpraClient(properties);

        OfpraConsultationResult result = client.consult(UUID.randomUUID(), UUID.randomUUID(), "R1");
        assertThat(result.status()).isEqualTo(PartnerExchangeStatus.UNKNOWN);
        assertThat(result.resultCode()).isEqualTo("HTTP_PENDING_INTEGRATION");
        assertThat(client.providerName()).isEqualTo("http");
    }
}

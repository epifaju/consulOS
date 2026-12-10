package com.consulos.partners.dgfip;

import com.consulos.common.BusinessException;
import com.consulos.partners.PartnersProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpDgfipClientTest {

    @Test
    void consult_withoutCredentials_throwsMisconfigured() {
        PartnersProperties properties = new PartnersProperties();
        HttpDgfipClient client = new HttpDgfipClient(properties);

        assertThatThrownBy(() -> client.consult(UUID.randomUUID(), UUID.randomUUID(), "id", "2024"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("PARTNER_MISCONFIGURED");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });
    }
}

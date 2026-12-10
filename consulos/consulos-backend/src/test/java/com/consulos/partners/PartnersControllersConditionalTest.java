package com.consulos.partners;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class PartnersControllersConditionalTest {

    @Test
    void flagOff_doesNotLoadPartnersConfig() {
        new ApplicationContextRunner()
                .withUserConfiguration(PartnersConfig.class)
                .withPropertyValues("consulos.partners.enabled=false")
                .run(ctx -> {
                    assertThat(ctx).doesNotHaveBean(PartnersConfig.class);
                    assertThat(ctx).doesNotHaveBean(PartnersProperties.class);
                });
    }

    @Test
    void flagOn_loadsStubClients() {
        new ApplicationContextRunner()
                .withUserConfiguration(PartnersConfig.class)
                .withPropertyValues(
                        "consulos.partners.enabled=true",
                        "consulos.partners.provider=stub"
                )
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(PartnersProperties.class);
                    assertThat(ctx).hasBean("stubOfpraClient");
                    assertThat(ctx).hasBean("stubDgfipClient");
                });
    }

    @Test
    void flagOn_httpWithoutCredentials_stillLoadsHttpClients() {
        new ApplicationContextRunner()
                .withUserConfiguration(PartnersConfig.class)
                .withPropertyValues(
                        "consulos.partners.enabled=true",
                        "consulos.partners.provider=http"
                )
                .run(ctx -> {
                    assertThat(ctx).hasBean("httpOfpraClient");
                    assertThat(ctx).hasBean("httpDgfipClient");
                    assertThat(ctx).doesNotHaveBean("stubOfpraClient");
                });
    }
}

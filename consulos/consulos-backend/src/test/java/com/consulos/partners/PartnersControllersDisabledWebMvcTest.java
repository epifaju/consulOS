package com.consulos.partners;

import com.consulos.partners.dgfip.DgfipConsultationController;
import com.consulos.partners.exchange.DossierPartnerExchangeController;
import com.consulos.partners.exchange.PartnerExchangeController;
import com.consulos.partners.ofpra.OfpraConsultationController;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Flag off : les controllers @ConditionalOnProperty ne sont pas des beans.
 * (ApplicationContextRunner évite les collisions de contexte WebMvc entre slices.)
 */
class PartnersControllersDisabledWebMvcTest {

    @Test
    void flagOff_partnerControllersNotLoaded() {
        new ApplicationContextRunner()
                .withUserConfiguration(
                        PartnersStatusController.class,
                        OfpraConsultationController.class,
                        DgfipConsultationController.class,
                        PartnerExchangeController.class,
                        DossierPartnerExchangeController.class
                )
                .withPropertyValues("consulos.partners.enabled=false")
                .run(ctx -> {
                    assertThat(ctx).doesNotHaveBean(PartnersStatusController.class);
                    assertThat(ctx).doesNotHaveBean(OfpraConsultationController.class);
                    assertThat(ctx).doesNotHaveBean(DgfipConsultationController.class);
                    assertThat(ctx).doesNotHaveBean(PartnerExchangeController.class);
                    assertThat(ctx).doesNotHaveBean(DossierPartnerExchangeController.class);
                });
    }
}

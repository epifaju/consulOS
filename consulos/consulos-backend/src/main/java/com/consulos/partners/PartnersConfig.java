package com.consulos.partners;

import com.consulos.partners.dgfip.DgfipClient;
import com.consulos.partners.dgfip.HttpDgfipClient;
import com.consulos.partners.dgfip.StubDgfipClient;
import com.consulos.partners.ofpra.HttpOfpraClient;
import com.consulos.partners.ofpra.OfpraClient;
import com.consulos.partners.ofpra.StubOfpraClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PartnersProperties.class)
@ConditionalOnProperty(prefix = "consulos.partners", name = "enabled", havingValue = "true")
public class PartnersConfig {

    @Bean
    @ConditionalOnProperty(prefix = "consulos.partners", name = "provider", havingValue = "stub", matchIfMissing = true)
    OfpraClient stubOfpraClient() {
        return new StubOfpraClient();
    }

    @Bean
    @ConditionalOnProperty(prefix = "consulos.partners", name = "provider", havingValue = "stub", matchIfMissing = true)
    DgfipClient stubDgfipClient() {
        return new StubDgfipClient();
    }

    @Bean
    @ConditionalOnProperty(prefix = "consulos.partners", name = "provider", havingValue = "http")
    OfpraClient httpOfpraClient(PartnersProperties properties) {
        return new HttpOfpraClient(properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "consulos.partners", name = "provider", havingValue = "http")
    DgfipClient httpDgfipClient(PartnersProperties properties) {
        return new HttpDgfipClient(properties);
    }

    @Bean
    @ConditionalOnMissingBean(OfpraClient.class)
    OfpraClient misconfiguredOfpraClient() {
        return MisconfiguredPartnerClients.ofpra();
    }

    @Bean
    @ConditionalOnMissingBean(DgfipClient.class)
    DgfipClient misconfiguredDgfipClient() {
        return MisconfiguredPartnerClients.dgfip();
    }
}

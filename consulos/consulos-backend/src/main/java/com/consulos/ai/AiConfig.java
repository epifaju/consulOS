package com.consulos.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
@ConditionalOnProperty(prefix = "consulos.ai", name = "enabled", havingValue = "true")
public class AiConfig {

    @Bean
    AiDecisionGuard aiDecisionGuard() {
        return new AiDecisionGuard();
    }

    @Bean
    @ConditionalOnProperty(prefix = "consulos.ai", name = "provider", havingValue = "mock", matchIfMissing = true)
    AiAssistProvider mockAiAssistProvider() {
        return new MockAiAssistProvider();
    }

    @Bean
    @ConditionalOnProperty(prefix = "consulos.ai", name = "provider", havingValue = "local")
    AiAssistProvider localAiAssistProvider(AiProperties properties) {
        return new LocalAiAssistProvider(properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "consulos.ai", name = "provider", havingValue = "http")
    AiAssistProvider httpAiAssistProvider(AiProperties properties) {
        return new HttpAiAssistProvider(properties);
    }
}

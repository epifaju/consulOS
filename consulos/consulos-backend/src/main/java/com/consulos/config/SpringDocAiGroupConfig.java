package com.consulos.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "consulos.ai", name = "enabled", havingValue = "true")
public class SpringDocAiGroupConfig {

    @Bean
    GroupedOpenApi mvpAiApi() {
        return GroupedOpenApi.builder()
                .group("15-ai")
                .pathsToMatch("/ai/**")
                .build();
    }
}

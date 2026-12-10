package com.consulos.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiLocalEndpointGuardTest {

    @Test
    void isLoopbackOrBlank_acceptsLoopbackHosts() {
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank(null)).isTrue();
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank("")).isTrue();
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank("http://127.0.0.1:11434")).isTrue();
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank("http://localhost:11434/v1")).isTrue();
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank("http://[::1]:11434")).isTrue();
    }

    @Test
    void isLoopbackOrBlank_rejectsNonLoopback() {
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank("http://ollama.internal:11434")).isFalse();
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank("https://ai.example.com")).isFalse();
        assertThat(AiLocalEndpointGuard.isLoopbackOrBlank("not-a-uri")).isFalse();
    }
}

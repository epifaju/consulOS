package com.consulos.ai;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

/**
 * Valide que l'URL du provider local IA est en loopback lorsque {@code allow-external=false}.
 */
public final class AiLocalEndpointGuard {

    private static final Set<String> LOOPBACK_HOSTS = Set.of(
            "127.0.0.1",
            "localhost",
            "::1",
            "[::1]"
    );

    private AiLocalEndpointGuard() {
    }

    /**
     * @return {@code true} si host loopback ou URL vide / non parsable (autre couche gère l'erreur)
     */
    public static boolean isLoopbackOrBlank(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return true;
        }
        try {
            URI uri = URI.create(baseUrl.trim());
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                // host manquant (ex. chemin relatif) → pas loopback
                return false;
            }
            String normalized = host.toLowerCase(Locale.ROOT);
            if (LOOPBACK_HOSTS.contains(normalized)) {
                return true;
            }
            // IPv6 sans crochets parfois exposé par getHost
            return "::1".equals(normalized);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}

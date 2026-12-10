package com.consulos.partners;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "consulos.partners")
public class PartnersProperties {

    /** Désactivé par défaut (façades optionnelles Vague D). */
    private boolean enabled = false;

    /** stub (défaut) ou http */
    private String provider = "stub";

    private final PartnerEndpoint ofpra = new PartnerEndpoint();
    private final PartnerEndpoint dgfip = new PartnerEndpoint();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public PartnerEndpoint getOfpra() {
        return ofpra;
    }

    public PartnerEndpoint getDgfip() {
        return dgfip;
    }

    public static class PartnerEndpoint {
        private boolean enabled = false;
        private String baseUrl = "";
        private String apiKey = "";
        private String clientId = "";
        private String clientSecret = "";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getClientSecret() {
            return clientSecret;
        }

        public void setClientSecret(String clientSecret) {
            this.clientSecret = clientSecret;
        }

        public boolean hasHttpCredentials() {
            return baseUrl != null && !baseUrl.isBlank()
                    && apiKey != null && !apiKey.isBlank();
        }
    }
}

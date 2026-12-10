package com.consulos.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "consulos.ai")
public class AiProperties {

    private boolean enabled = false;

    /** mock | local | http */
    private String provider = "mock";

    private boolean allowExternal = false;

    private final Local local = new Local();

    private final Http http = new Http();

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

    public boolean isAllowExternal() {
        return allowExternal;
    }

    public void setAllowExternal(boolean allowExternal) {
        this.allowExternal = allowExternal;
    }

    public Local getLocal() {
        return local;
    }

    public Http getHttp() {
        return http;
    }

    public static class Local {
        private String baseUrl = "";

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }
    }

    public static class Http {
        private String baseUrl = "";
        private String apiKey = "";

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
    }
}

package com.consulos.usager.doublon;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "consulos.usagers.doublons")
public class UsagerDoublonsProperties {

    /**
     * Seuil minimal de similarité nom/prénom pour le motif FUZZY (0–1).
     */
    private double fuzzyThreshold = 0.85;

    public double getFuzzyThreshold() {
        return fuzzyThreshold;
    }

    public void setFuzzyThreshold(double fuzzyThreshold) {
        this.fuzzyThreshold = fuzzyThreshold;
    }
}

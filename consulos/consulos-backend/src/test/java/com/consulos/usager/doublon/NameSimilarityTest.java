package com.consulos.usager.doublon;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class NameSimilarityTest {

    @Test
    void similarity_identicalNames_isOne() {
        assertThat(NameSimilarity.similarity("Camara", "camara")).isEqualTo(1.0);
    }

    @Test
    void similarity_closeNames_isAboveFuzzyDefault() {
        assertThat(NameSimilarity.similarity("Camara", "Camarra"))
                .isGreaterThanOrEqualTo(0.85);
    }

    @Test
    void combinedScore_averagesNomAndPrenom() {
        double score = NameSimilarity.combinedScore("Camara", "Mamadou", "Camara", "Mamadu");
        assertThat(score).isCloseTo(
                (NameSimilarity.similarity("Camara", "Camara")
                        + NameSimilarity.similarity("Mamadou", "Mamadu")) / 2.0,
                within(0.0001)
        );
    }
}

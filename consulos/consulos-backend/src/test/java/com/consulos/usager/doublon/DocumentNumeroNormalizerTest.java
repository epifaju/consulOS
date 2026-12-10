package com.consulos.usager.doublon;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentNumeroNormalizerTest {

    @Test
    void normalize_stripsSpacesDashesAndLowercases() {
        assertThat(DocumentNumeroNormalizer.normalize(" AB-12 34 ")).isEqualTo("ab1234");
        assertThat(DocumentNumeroNormalizer.normalize(null)).isEmpty();
    }
}

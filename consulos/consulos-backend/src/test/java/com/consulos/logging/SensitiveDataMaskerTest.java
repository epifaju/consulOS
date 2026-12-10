package com.consulos.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class SensitiveDataMaskerTest {

    @Test
    void maskEmail_null_returnsNull() {
        assertThat(SensitiveDataMasker.maskEmail(null)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\t"})
    void maskEmail_blank_returnsMaskWithoutThrowing(String input) {
        assertThatCode(() -> SensitiveDataMasker.maskEmail(input)).doesNotThrowAnyException();
        assertThat(SensitiveDataMasker.maskEmail(input)).isEqualTo("***");
    }

    @ParameterizedTest
    @CsvSource({
            "mamadou.camara@email.com, m***@email.com",
            "a@b.co, a***@b.co",
            "user+tag@example.com, u***@example.com",
            "agent@mail.consulat.gov.gn, a***@mail.consulat.gov.gn",
            "  Jean.Dupont@Poste.Example.ORG  , J***@Poste.Example.ORG"
    })
    void maskEmail_validForms(String input, String expected) {
        assertThat(SensitiveDataMasker.maskEmail(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "pas-un-email",
            "@nodomain",
            "local@",
            "a@b@c.com",
            "local@domain with space"
    })
    void maskEmail_invalid_returnsMask(String input) {
        assertThat(SensitiveDataMasker.maskEmail(input)).isEqualTo("***");
    }

    @Test
    void maskDocumentNumber_null_returnsNull() {
        assertThat(SensitiveDataMasker.maskDocumentNumber(null)).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "P12345678, ****5678",
            "CNI998877, ****8877",
            "AB-12-CD-3456, ****3456",
            "  xy987654  , ****7654"
    })
    void maskDocumentNumber_longEnough_keepsLast4Alnum(String input, String expected) {
        assertThat(SensitiveDataMasker.maskDocumentNumber(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "A", "AB", "ABC", "ABCD", "12-34", "P12"})
    void maskDocumentNumber_shortOrBlank_returnsStars(String input) {
        assertThat(SensitiveDataMasker.maskDocumentNumber(input)).isEqualTo("****");
    }

    @Test
    void maskDocumentNumber_unicodeLettersCountedAsAlnum() {
        // 6 lettres → garde les 4 dernières
        assertThat(SensitiveDataMasker.maskDocumentNumber("ÇaBédé")).isEqualTo("****Bédé");
    }

    @Test
    void maskPhone_null_returnsNull() {
        assertThat(SensitiveDataMasker.maskPhone(null)).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "+221771234567, ****4567",
            "06 12 34 56 78, ****5678",
            "12345, ****2345"
    })
    void maskPhone_keepsLast4Digits(String input, String expected) {
        assertThat(SensitiveDataMasker.maskPhone(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "12", "1234", "ab-cd"})
    void maskPhone_shortOrBlank_returnsStars(String input) {
        assertThat(SensitiveDataMasker.maskPhone(input)).isEqualTo("****");
    }
}

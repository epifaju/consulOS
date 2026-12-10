package com.consulos.partners.exchange;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PartnerRequestFingerprintTest {

    @Test
    void of_isDeterministicAndHex() {
        UUID dossierId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID usagerId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

        String a = PartnerRequestFingerprint.of(Partner.OFPRA, dossierId, usagerId, "ref-1");
        String b = PartnerRequestFingerprint.of(Partner.OFPRA, dossierId, usagerId, "REF-1");

        assertThat(a).isEqualTo(b);
        assertThat(a).matches("[0-9a-f]{64}");
    }

    @Test
    void of_differsByPartner() {
        UUID dossierId = UUID.randomUUID();
        UUID usagerId = UUID.randomUUID();
        String ofpra = PartnerRequestFingerprint.of(Partner.OFPRA, dossierId, usagerId, "x");
        String dgfip = PartnerRequestFingerprint.of(Partner.DGFIP, dossierId, usagerId, "x");
        assertThat(ofpra).isNotEqualTo(dgfip);
    }
}

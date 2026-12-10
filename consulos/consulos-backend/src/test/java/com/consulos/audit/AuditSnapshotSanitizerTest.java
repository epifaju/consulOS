package com.consulos.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuditSnapshotSanitizerTest {

    private AuditSnapshotSanitizer sanitizer;

    @BeforeEach
    void setUp() {
        sanitizer = new AuditSnapshotSanitizer(new ObjectMapper());
    }

    @Test
    void sanitize_shouldRedactPartnerAndAiSensitiveFields() {
        UUID dossierId = UUID.randomUUID();
        UUID usagerId = UUID.randomUUID();
        record PartnerRequest(UUID dossierId, UUID usagerId, String identifiantFiscal, String referenceExterne) {
        }
        record AiPayload(String intent, String draft, String instruction, String text, String requestFingerprint) {
        }

        Object partner = sanitizer.sanitize(new PartnerRequest(dossierId, usagerId, "12 345 678", "REF-SECRET"));
        Object ai = sanitizer.sanitize(new AiPayload(
                "reformuler",
                "brouillon confidentiel",
                "instruction interne",
                "sortie modèle IA",
                "abc123fingerprint"
        ));

        @SuppressWarnings("unchecked")
        Map<String, Object> partnerMap = (Map<String, Object>) partner;
        assertThat(partnerMap.get("dossierId").toString()).isEqualTo(dossierId.toString());
        assertThat(partnerMap.get("usagerId").toString()).isEqualTo(usagerId.toString());
        assertThat(partnerMap.get("identifiantFiscal")).isEqualTo("[REDACTED]");
        assertThat(partnerMap.get("referenceExterne")).isEqualTo("[REDACTED]");

        @SuppressWarnings("unchecked")
        Map<String, Object> aiMap = (Map<String, Object>) ai;
        assertThat(aiMap.get("intent")).isEqualTo("[REDACTED]");
        assertThat(aiMap.get("draft")).isEqualTo("[REDACTED]");
        assertThat(aiMap.get("instruction")).isEqualTo("[REDACTED]");
        assertThat(aiMap.get("text")).isEqualTo("[REDACTED]");
        assertThat(aiMap.get("requestFingerprint")).isEqualTo("abc123fingerprint");
    }

    @Test
    void sanitize_shouldKeepPartnerResultCodesAndIds() {
        UUID id = UUID.randomUUID();
        record PartnerResult(UUID id, UUID dossierId, String requestFingerprint, String resultCode, String status) {
        }

        Object sanitized = sanitizer.sanitize(
                new PartnerResult(id, UUID.randomUUID(), "fp-sha", "STUB_OK", "FOUND")
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) sanitized;
        assertThat(map.get("id").toString()).isEqualTo(id.toString());
        assertThat(map.get("requestFingerprint")).isEqualTo("fp-sha");
        assertThat(map.get("resultCode")).isEqualTo("STUB_OK");
        assertThat(map.get("status")).isEqualTo("FOUND");
    }
}

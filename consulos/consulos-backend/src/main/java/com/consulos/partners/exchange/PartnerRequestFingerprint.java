package com.consulos.partners.exchange;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Empreinte déterministe d'une requête partenaire (sans journaliser les valeurs brutes).
 */
public final class PartnerRequestFingerprint {

    private PartnerRequestFingerprint() {
    }

    public static String of(Partner partner, UUID dossierId, UUID usagerId, String... optionalParts) {
        StringBuilder raw = new StringBuilder()
                .append(partner.name())
                .append('|')
                .append(dossierId)
                .append('|')
                .append(usagerId);
        if (optionalParts != null) {
            for (String part : optionalParts) {
                raw.append('|').append(part == null ? "" : part.trim().toUpperCase());
            }
        }
        return sha256Hex(raw.toString());
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}

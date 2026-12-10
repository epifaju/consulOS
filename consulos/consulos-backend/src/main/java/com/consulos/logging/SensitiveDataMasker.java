package com.consulos.logging;

/**
 * Masquage PII pour logs SLF4J (PRD §6.2 / Vague A4).
 * Ne pas utiliser pour les réponses API ni {@code audit_logs}.
 */
public final class SensitiveDataMasker {

    private static final String MASK = "***";
    private static final String DOC_PREFIX = "****";

    private SensitiveDataMasker() {
    }

    /**
     * {@code mamadou.camara@email.com} → {@code m***@email.com}.
     * {@code null} → {@code null} ; blank / invalide → {@code ***}.
     */
    public static String maskEmail(String email) {
        if (email == null) {
            return null;
        }
        String trimmed = email.trim();
        if (trimmed.isEmpty()) {
            return MASK;
        }
        int at = trimmed.indexOf('@');
        if (at <= 0 || at != trimmed.lastIndexOf('@') || at == trimmed.length() - 1) {
            return MASK;
        }
        String local = trimmed.substring(0, at);
        String domain = trimmed.substring(at + 1).trim();
        if (local.isEmpty() || domain.isEmpty() || domain.contains(" ")) {
            return MASK;
        }
        return local.charAt(0) + MASK + "@" + domain;
    }

    /**
     * Garde les 4 derniers caractères alphanumériques : {@code P12345678} → {@code ****5678}.
     * Longueur alphanumérique ≤ 4 → {@code ****}. {@code null} → {@code null}.
     */
    public static String maskDocumentNumber(String numeroDocument) {
        if (numeroDocument == null) {
            return null;
        }
        String trimmed = numeroDocument.trim();
        if (trimmed.isEmpty()) {
            return DOC_PREFIX;
        }
        StringBuilder alnum = new StringBuilder(trimmed.length());
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                alnum.append(c);
            }
        }
        if (alnum.length() <= 4) {
            return DOC_PREFIX;
        }
        return DOC_PREFIX + alnum.substring(alnum.length() - 4);
    }

    /**
     * Bonus : garde les 4 derniers chiffres. {@code null} → {@code null} ; trop court → {@code ****}.
     */
    public static String maskPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String trimmed = phone.trim();
        if (trimmed.isEmpty()) {
            return DOC_PREFIX;
        }
        StringBuilder digits = new StringBuilder(trimmed.length());
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            }
        }
        if (digits.length() <= 4) {
            return DOC_PREFIX;
        }
        return DOC_PREFIX + digits.substring(digits.length() - 4);
    }
}

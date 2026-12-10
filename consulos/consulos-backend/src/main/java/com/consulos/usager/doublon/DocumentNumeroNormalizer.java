package com.consulos.usager.doublon;

final class DocumentNumeroNormalizer {

    private DocumentNumeroNormalizer() {
    }

    /**
     * Lowercase + suppression espaces et tirets.
     */
    static String normalize(String numeroDocument) {
        if (numeroDocument == null) {
            return "";
        }
        return numeroDocument
                .toLowerCase()
                .replace(" ", "")
                .replace("-", "")
                .trim();
    }
}

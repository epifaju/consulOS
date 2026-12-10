package com.consulos.usager.doublon;

import org.apache.commons.codec.language.DoubleMetaphone;
import org.apache.commons.codec.language.Soundex;

/**
 * Encodage phonétique : Double Metaphone (primaire) avec repli Soundex.
 */
final class PhoneticEncoder {

    private static final DoubleMetaphone METAPHONE = new DoubleMetaphone();
    private static final Soundex SOUNDEX = new Soundex();

    static {
        METAPHONE.setMaxCodeLen(8);
    }

    private PhoneticEncoder() {
    }

    static boolean matches(String left, String right) {
        if (left == null || right == null || left.isBlank() || right.isBlank()) {
            return false;
        }
        String a = left.trim();
        String b = right.trim();
        String metaAPrimary = METAPHONE.doubleMetaphone(a, false);
        String metaBPrimary = METAPHONE.doubleMetaphone(b, false);
        String metaAAlt = METAPHONE.doubleMetaphone(a, true);
        String metaBAlt = METAPHONE.doubleMetaphone(b, true);
        if (codesEqual(metaAPrimary, metaBPrimary)
                || codesEqual(metaAPrimary, metaBAlt)
                || codesEqual(metaAAlt, metaBPrimary)
                || codesEqual(metaAAlt, metaBAlt)) {
            return true;
        }
        try {
            return SOUNDEX.encode(a).equals(SOUNDEX.encode(b));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static boolean codesEqual(String left, String right) {
        return left != null && !left.isBlank() && left.equals(right);
    }
}

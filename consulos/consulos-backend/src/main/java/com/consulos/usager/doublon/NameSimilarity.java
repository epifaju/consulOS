package com.consulos.usager.doublon;

/**
 * Similarité normalisée (1 − distance de Levenshtein / max longueur).
 */
final class NameSimilarity {

    private NameSimilarity() {
    }

    static double similarity(String left, String right) {
        if (left == null || right == null) {
            return 0.0;
        }
        String a = left.trim().toLowerCase();
        String b = right.trim().toLowerCase();
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        if (a.equals(b)) {
            return 1.0;
        }
        int distance = levenshtein(a, b);
        int maxLen = Math.max(a.length(), b.length());
        return 1.0 - ((double) distance / (double) maxLen);
    }

    /**
     * Score combiné nom (+ prénom si les deux côtés sont renseignés).
     */
    static double combinedScore(String nomQuery, String prenomQuery, String nomCandidate, String prenomCandidate) {
        double nomScore = similarity(nomQuery, nomCandidate);
        if (prenomQuery == null || prenomQuery.isBlank()
                || prenomCandidate == null || prenomCandidate.isBlank()) {
            return nomScore;
        }
        double prenomScore = similarity(prenomQuery, prenomCandidate);
        return (nomScore + prenomScore) / 2.0;
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(
                        Math.min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                );
            }
            int[] swap = prev;
            prev = curr;
            curr = swap;
        }
        return prev[b.length()];
    }
}

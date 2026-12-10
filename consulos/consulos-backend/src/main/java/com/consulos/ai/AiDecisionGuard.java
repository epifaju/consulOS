package com.consulos.ai;

import com.consulos.common.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Garde-fou lexical : refuse les demandes de décision automatisée de visa / issue administrative.
 */
public class AiDecisionGuard {

    private static final Pattern DECISION_PATTERN = Pattern.compile(
            "(?i)"
                    + "(accorder\\s+(le\\s+)?visa|refuser\\s+(le\\s+)?visa|décision\\s+(de\\s+)?visa|"
                    + "decision\\s+(de\\s+)?visa|approve\\s+(the\\s+)?visa|deny\\s+(the\\s+)?visa|"
                    + "grant\\s+(the\\s+)?visa|refuse\\s+(the\\s+)?visa|"
                    + "recommandation\\s+(de\\s+)?(décision|decision)|"
                    + "doit[- ]?(on|je)\\s+(accorder|refuser)|"
                    + "score\\s+(de\\s+)?(décision|decision|risque)|"
                    + "automatiquement\\s+(accorder|refuser)|"
                    + "auto[- ]?approve|auto[- ]?deny|"
                    + "issue\\s+administrative\\s+automatique)"
    );

    public void assertNotDecisionRequest(String... texts) {
        if (texts == null) {
            return;
        }
        for (String text : texts) {
            if (text == null || text.isBlank()) {
                continue;
            }
            String normalized = text.toLowerCase(Locale.ROOT).trim();
            if (DECISION_PATTERN.matcher(normalized).find()) {
                throw new BusinessException(
                        "AI_DECISION_FORBIDDEN",
                        "L'IA assistive ne peut pas proposer une décision de visa ou d'issue administrative",
                        HttpStatus.BAD_REQUEST
                );
            }
        }
    }
}

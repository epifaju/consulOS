package com.consulos.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Redacte les champs sensibles des snapshots audit (partenaires, IA, PII affichage).
 * Conserve autant que possible ids, fingerprints et codes résultat.
 */
@Component
public final class AuditSnapshotSanitizer {

    private static final String REDACTED = "[REDACTED]";

    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "identifiantfiscal",
            "referenceexterne",
            "draft",
            "instruction",
            "intent",
            "text",
            "nomaffiche",
            "password",
            "motdepasse",
            "apikey",
            "api_key",
            "token",
            "secret"
    );

    private final ObjectMapper objectMapper;

    public AuditSnapshotSanitizer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Object sanitize(Object value) {
        if (value == null) {
            return null;
        }
        String typeName = value.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        if (typeName.contains("password") || typeName.contains("multipart")) {
            return REDACTED;
        }
        return redactValue(value);
    }

    @SuppressWarnings("unchecked")
    private Object redactValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            return redactMap((Map<String, Object>) map);
        }
        if (value instanceof Collection<?> collection) {
            List<Object> out = new ArrayList<>(collection.size());
            for (Object item : collection) {
                out.add(redactValue(item));
            }
            return out;
        }
        if (value instanceof Object[] array) {
            Object[] out = new Object[array.length];
            for (int i = 0; i < array.length; i++) {
                out[i] = redactValue(array[i]);
            }
            return out;
        }
        try {
            Map<String, Object> asMap = objectMapper.convertValue(value, Map.class);
            if (asMap == null || asMap.isEmpty()) {
                return value;
            }
            // Primitives / UUID / enums convertissent souvent en map vide ou non pertinente
            if (isLikelyBeanMap(asMap, value)) {
                return redactMap(asMap);
            }
            return value;
        } catch (IllegalArgumentException ex) {
            return value;
        }
    }

    private boolean isLikelyBeanMap(Map<String, Object> asMap, Object original) {
        if (original instanceof String || original instanceof Number || original instanceof Boolean
                || original instanceof Enum<?> || original instanceof java.util.UUID
                || original instanceof java.time.temporal.TemporalAccessor) {
            return false;
        }
        return !asMap.isEmpty();
    }

    private Map<String, Object> redactMap(Map<String, Object> source) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();
            if (key != null && isSensitiveKey(key)) {
                if (val != null) {
                    out.put(key, REDACTED);
                } else {
                    out.put(key, null);
                }
            } else {
                out.put(key, redactValue(val));
            }
        }
        return out;
    }

    private static boolean isSensitiveKey(String key) {
        String normalized = key.toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
        if (SENSITIVE_KEYS.contains(normalized)) {
            return true;
        }
        return normalized.contains("password")
                || normalized.contains("secret")
                || normalized.contains("apikey")
                || normalized.contains("token");
    }
}

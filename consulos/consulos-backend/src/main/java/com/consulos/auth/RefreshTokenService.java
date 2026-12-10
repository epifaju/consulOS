package com.consulos.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(7);
    private static final Duration ROTATION_GRACE = Duration.ofSeconds(30);
    private static final String KEY_PREFIX = "rt:";
    private static final String GRACE_PREFIX = "rtg:";

    private final StringRedisTemplate redisTemplate;
    private final JwtService jwtService;

    public void saveRefreshToken(UUID userId, String token) {
        redisTemplate.opsForValue().set(key(userId, token), "1", REFRESH_TOKEN_TTL);
    }

    public boolean validateRefreshToken(UUID userId, String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(userId, token)));
    }

    /**
     * Rotation avec fenêtre de grâce : un second appel concurrent (StrictMode, intercepteur)
     * qui présente encore l'ancien jeton reçoit le successeur déjà émis, sans 401.
     * Passé ce délai, l'ancien jeton reste refusé.
     */
    public String rotateRefreshToken(UUID userId, String currentToken) {
        String graceKey = graceKey(userId, currentToken);
        String reused = redisTemplate.opsForValue().get(graceKey);
        if (reused != null) {
            return reused;
        }
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(key(userId, currentToken)))) {
            return null;
        }
        String newToken = jwtService.generateRefreshToken();
        Boolean won = redisTemplate.opsForValue().setIfAbsent(graceKey, newToken, ROTATION_GRACE);
        if (!Boolean.TRUE.equals(won)) {
            return redisTemplate.opsForValue().get(graceKey);
        }
        redisTemplate.delete(key(userId, currentToken));
        saveRefreshToken(userId, newToken);
        return newToken;
    }

    public void revokeRefreshToken(UUID userId, String token) {
        redisTemplate.delete(key(userId, token));
    }

    private String key(UUID userId, String token) {
        return KEY_PREFIX + userId + ":" + token;
    }

    private String graceKey(UUID userId, String token) {
        return GRACE_PREFIX + userId + ":" + token;
    }
}

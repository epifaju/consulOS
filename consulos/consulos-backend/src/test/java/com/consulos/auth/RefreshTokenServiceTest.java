package com.consulos.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private JwtService jwtService;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        org.mockito.Mockito.lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void saveRefreshToken_shouldStoreWithSevenDayTtl() {
        refreshTokenService.saveRefreshToken(userId, "refresh-token");

        verify(valueOperations).set("rt:" + userId + ":refresh-token", "1", Duration.ofDays(7));
    }

    @Test
    void validateRefreshToken_whenMatches_shouldReturnTrue() {
        when(redisTemplate.hasKey("rt:" + userId + ":refresh-token")).thenReturn(true);

        assertThat(refreshTokenService.validateRefreshToken(userId, "refresh-token")).isTrue();
    }

    @Test
    void validateRefreshToken_whenDifferent_shouldReturnFalse() {
        when(redisTemplate.hasKey("rt:" + userId + ":refresh-token")).thenReturn(false);

        assertThat(refreshTokenService.validateRefreshToken(userId, "refresh-token")).isFalse();
    }

    @Test
    void validateRefreshToken_whenMissing_shouldReturnFalse() {
        when(redisTemplate.hasKey("rt:" + userId + ":refresh-token")).thenReturn(false);

        assertThat(refreshTokenService.validateRefreshToken(userId, "refresh-token")).isFalse();
    }

    @Test
    void rotateRefreshToken_shouldDeleteOldAndStoreNew() {
        when(valueOperations.get("rtg:" + userId + ":refresh-token")).thenReturn(null);
        when(redisTemplate.hasKey("rt:" + userId + ":refresh-token")).thenReturn(true);
        when(jwtService.generateRefreshToken()).thenReturn("new-refresh");
        when(valueOperations.setIfAbsent(
                eq("rtg:" + userId + ":refresh-token"),
                eq("new-refresh"),
                eq(Duration.ofSeconds(30)))).thenReturn(true);

        String rotated = refreshTokenService.rotateRefreshToken(userId, "refresh-token");

        assertThat(rotated).isEqualTo("new-refresh");
        verify(redisTemplate).delete("rt:" + userId + ":refresh-token");
        verify(valueOperations).set(eq("rt:" + userId + ":new-refresh"), eq("1"), eq(Duration.ofDays(7)));
    }

    @Test
    void rotateRefreshToken_whenGraceHit_shouldReuseSuccessor() {
        when(valueOperations.get("rtg:" + userId + ":refresh-token")).thenReturn("already-issued");

        String rotated = refreshTokenService.rotateRefreshToken(userId, "refresh-token");

        assertThat(rotated).isEqualTo("already-issued");
    }

    @Test
    void revokeRefreshToken_shouldDeleteKey() {
        refreshTokenService.revokeRefreshToken(userId, "refresh-token");

        verify(redisTemplate).delete("rt:" + userId + ":refresh-token");
    }
}

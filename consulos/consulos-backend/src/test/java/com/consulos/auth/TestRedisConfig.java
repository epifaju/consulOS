package com.consulos.auth;

import jakarta.annotation.PreDestroy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import redis.embedded.RedisServer;

import java.io.IOException;

/**
 * Redis embarqué partagé entre contextes Spring de test (port 6370).
 * Évite les échecs de bind Windows quand plusieurs {@code @SpringBootTest}
 * démarrent chacun leur propre processus Redis.
 */
@TestConfiguration
public class TestRedisConfig {

    public static final int PORT = 6370;

    private static final Object LOCK = new Object();
    private static RedisServer sharedServer;
    private static int refCount;

    @Bean(destroyMethod = "")
    RedisServer embeddedRedisServer() throws IOException {
        synchronized (LOCK) {
            if (sharedServer == null || !sharedServer.isActive()) {
                sharedServer = RedisServer.newRedisServer()
                        .port(PORT)
                        .setting("requirepass redis_dev_pass")
                        .build();
                sharedServer.start();
            }
            refCount++;
            return sharedServer;
        }
    }

    @PreDestroy
    void releaseRedis() throws IOException {
        synchronized (LOCK) {
            refCount = Math.max(0, refCount - 1);
            if (refCount == 0 && sharedServer != null) {
                if (sharedServer.isActive()) {
                    sharedServer.stop();
                }
                sharedServer = null;
            }
        }
    }
}

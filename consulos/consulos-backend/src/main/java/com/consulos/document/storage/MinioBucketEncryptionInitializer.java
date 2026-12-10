package com.consulos.document.storage;

import io.minio.MinioClient;
import io.minio.SetBucketEncryptionArgs;
import io.minio.messages.SseConfiguration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Active le chiffrement bucket SSE-S3 (AES-256) sur le bucket documents MinIO au démarrage.
 * Pas de SSE-C ni de KMS côté client.
 * <p>
 * En profil {@code prod} (ou si {@code consulos.minio.sse-fail-fast=true}) : fail-fast au démarrage.
 * Hors prod : fail-open avec ERROR log (tests / MinIO absent).
 */
@Slf4j
@Component
@Order(100)
public class MinioBucketEncryptionInitializer implements ApplicationRunner {

    private final MinioClient minioClient;
    private final boolean sseEnabled;
    private final String bucket;
    private final boolean sseFailFast;

    public MinioBucketEncryptionInitializer(
            MinioClient minioClient,
            @Value("${consulos.minio.sse-enabled:true}") boolean sseEnabled,
            @Value("${consulos.minio.bucket:consulos-docs}") String bucket,
            @Value("${consulos.minio.sse-fail-fast:}") String sseFailFastRaw,
            Environment environment
    ) {
        this.minioClient = minioClient;
        this.sseEnabled = sseEnabled;
        this.bucket = bucket;
        this.sseFailFast = resolveFailFast(sseFailFastRaw, environment);
    }

    static boolean resolveFailFast(String sseFailFastRaw, Environment environment) {
        if (StringUtils.hasText(sseFailFastRaw)) {
            return Boolean.parseBoolean(sseFailFastRaw.trim());
        }
        return environment.matchesProfiles("prod");
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!sseEnabled) {
            log.info("Chiffrement MinIO SSE-S3 désactivé (consulos.minio.sse-enabled=false)");
            return;
        }
        try {
            minioClient.setBucketEncryption(
                    SetBucketEncryptionArgs.builder()
                            .bucket(bucket)
                            .config(SseConfiguration.newConfigWithSseS3Rule())
                            .build()
            );
            log.info("Chiffrement bucket MinIO SSE-S3 (AES-256) activé: {}", bucket);
        } catch (Exception ex) {
            log.error(
                    "Chiffrement MinIO SSE-S3 non appliqué pour le bucket {} : {}",
                    bucket,
                    ex.getMessage()
            );
            if (sseFailFast) {
                throw new IllegalStateException(
                        "Chiffrement MinIO SSE-S3 obligatoire non appliqué pour le bucket " + bucket,
                        ex
                );
            }
        }
    }
}

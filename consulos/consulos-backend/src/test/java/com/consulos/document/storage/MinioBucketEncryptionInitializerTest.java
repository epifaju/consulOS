package com.consulos.document.storage;

import io.minio.MinioClient;
import io.minio.SetBucketEncryptionArgs;
import io.minio.messages.SseAlgorithm;
import io.minio.messages.SseConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.env.Environment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinioBucketEncryptionInitializerTest {

    private static final String BUCKET = "consulos-docs";

    @Mock
    private MinioClient minioClient;

    @Mock
    private Environment environment;

    @Test
    void run_whenSseEnabled_invokesSetBucketEncryptionWithSseS3() throws Exception {
        when(environment.matchesProfiles("prod")).thenReturn(false);
        MinioBucketEncryptionInitializer initializer =
                new MinioBucketEncryptionInitializer(minioClient, true, BUCKET, "", environment);

        initializer.run(new DefaultApplicationArguments(new String[]{}));

        ArgumentCaptor<SetBucketEncryptionArgs> captor = ArgumentCaptor.forClass(SetBucketEncryptionArgs.class);
        verify(minioClient).setBucketEncryption(captor.capture());

        SetBucketEncryptionArgs args = captor.getValue();
        assertThat(args.bucket()).isEqualTo(BUCKET);
        SseConfiguration config = args.config();
        assertThat(config).isNotNull();
        assertThat(config.rule()).isNotNull();
        assertThat(config.rule().sseAlgorithm()).isEqualTo(SseAlgorithm.AES256);
        assertThat(config.rule().kmsMasterKeyId()).isNull();
    }

    @Test
    void run_whenSseDisabled_doesNotCallMinio() throws Exception {
        MinioBucketEncryptionInitializer initializer =
                new MinioBucketEncryptionInitializer(minioClient, false, BUCKET, "", environment);

        initializer.run(new DefaultApplicationArguments(new String[]{}));

        verify(minioClient, never()).setBucketEncryption(any());
    }

    @Test
    void run_whenMinioUnavailable_outsideProd_doesNotPropagate() throws Exception {
        when(environment.matchesProfiles("prod")).thenReturn(false);
        doThrow(new RuntimeException("connection refused"))
                .when(minioClient)
                .setBucketEncryption(any(SetBucketEncryptionArgs.class));

        MinioBucketEncryptionInitializer initializer =
                new MinioBucketEncryptionInitializer(minioClient, true, BUCKET, "", environment);

        assertThatCode(() -> initializer.run(new DefaultApplicationArguments(new String[]{})))
                .doesNotThrowAnyException();
    }

    @Test
    void run_whenMinioUnavailable_andProdProfile_failsFast() throws Exception {
        when(environment.matchesProfiles("prod")).thenReturn(true);
        doThrow(new RuntimeException("connection refused"))
                .when(minioClient)
                .setBucketEncryption(any(SetBucketEncryptionArgs.class));

        MinioBucketEncryptionInitializer initializer =
                new MinioBucketEncryptionInitializer(minioClient, true, BUCKET, "", environment);

        assertThatThrownBy(() -> initializer.run(new DefaultApplicationArguments(new String[]{})))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(BUCKET);
    }

    @Test
    void run_whenMinioUnavailable_andFailFastPropertyTrue_failsFast() throws Exception {
        doThrow(new RuntimeException("connection refused"))
                .when(minioClient)
                .setBucketEncryption(any(SetBucketEncryptionArgs.class));

        MinioBucketEncryptionInitializer initializer =
                new MinioBucketEncryptionInitializer(minioClient, true, BUCKET, "true", environment);

        assertThatThrownBy(() -> initializer.run(new DefaultApplicationArguments(new String[]{})))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void run_whenMinioUnavailable_andFailFastPropertyFalse_doesNotPropagateEvenInProd() throws Exception {
        doThrow(new RuntimeException("connection refused"))
                .when(minioClient)
                .setBucketEncryption(any(SetBucketEncryptionArgs.class));

        MinioBucketEncryptionInitializer initializer =
                new MinioBucketEncryptionInitializer(minioClient, true, BUCKET, "false", environment);

        assertThatCode(() -> initializer.run(new DefaultApplicationArguments(new String[]{})))
                .doesNotThrowAnyException();
    }

    @Test
    void resolveFailFast_defaultsToProdProfileWhenPropertyBlank() {
        when(environment.matchesProfiles("prod")).thenReturn(true);
        assertThat(MinioBucketEncryptionInitializer.resolveFailFast("", environment)).isTrue();
        assertThat(MinioBucketEncryptionInitializer.resolveFailFast(null, environment)).isTrue();

        when(environment.matchesProfiles("prod")).thenReturn(false);
        assertThat(MinioBucketEncryptionInitializer.resolveFailFast("  ", environment)).isFalse();
    }
}

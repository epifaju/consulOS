package com.consulos.audit.retention;

import com.consulos.auth.TestRedisConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestRedisConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class AuditRetentionSqlIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("consulos_test")
            .withUsername("consulos")
            .withPassword("consulos_test")
            .withStartupTimeout(Duration.ofMinutes(3));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.port", () -> 6371);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AuditPurgeNativeRepository purgeNativeRepository;

    private UUID organisationId;
    private UUID otherOrganisationId;

    @BeforeEach
    void setUp() {
        organisationId = jdbcTemplate.queryForObject(
                "SELECT id FROM organisations WHERE code = 'GNB-FR'", UUID.class);
        otherOrganisationId = jdbcTemplate.queryForObject(
                "SELECT id FROM organisations WHERE code = 'SEN-FR'", UUID.class);

        jdbcTemplate.update("DELETE FROM audit_retention_runs");
        jdbcTemplate.update("DELETE FROM organisation_audit_settings");
        // Purge via fonction SQL (bypass trigger) pour nettoyer les fixtures
        jdbcTemplate.queryForObject(
                "SELECT purge_audit_logs(?, ?)",
                Integer.class,
                organisationId,
                OffsetDateTime.parse("2999-01-01T00:00:00Z")
        );
        jdbcTemplate.queryForObject(
                "SELECT purge_audit_logs(?, ?)",
                Integer.class,
                otherOrganisationId,
                OffsetDateTime.parse("2999-01-01T00:00:00Z")
        );
    }

    @Test
    void updateAuditLog_isBlockedByTrigger() {
        UUID logId = insertAuditLog(organisationId, OffsetDateTime.parse("2010-01-01T00:00:00Z"));

        assertThatThrownBy(() ->
                jdbcTemplate.update("UPDATE audit_logs SET action = 'HACK' WHERE id = ?", logId)
        )
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("audit_logs_append_only");
    }

    @Test
    void deleteAuditLog_direct_isBlockedByTrigger() {
        UUID logId = insertAuditLog(organisationId, OffsetDateTime.parse("2010-01-01T00:00:00Z"));

        assertThatThrownBy(() ->
                jdbcTemplate.update("DELETE FROM audit_logs WHERE id = ?", logId)
        )
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("audit_logs_append_only");
    }

    @Test
    void purgeFunction_deletesOnlyTargetOrgOlderThanCutoff() {
        insertAuditLog(organisationId, OffsetDateTime.parse("2010-06-01T00:00:00Z"));
        insertAuditLog(organisationId, OffsetDateTime.parse("2025-06-01T00:00:00Z"));
        insertAuditLog(otherOrganisationId, OffsetDateTime.parse("2010-06-01T00:00:00Z"));

        OffsetDateTime before = OffsetDateTime.parse("2020-01-01T00:00:00Z");
        int candidates = purgeNativeRepository.countCandidates(organisationId, before);
        assertThat(candidates).isEqualTo(1);

        int deleted = purgeNativeRepository.purgeViaSqlFunction(organisationId, before);
        assertThat(deleted).isEqualTo(1);

        Integer remainingOrg = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE organisation_id = ?",
                Integer.class,
                organisationId
        );
        Integer remainingOther = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE organisation_id = ?",
                Integer.class,
                otherOrganisationId
        );
        assertThat(remainingOrg).isEqualTo(1);
        assertThat(remainingOther).isEqualTo(1);
    }

    private UUID insertAuditLog(UUID orgId, OffsetDateTime createdAt) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                        INSERT INTO audit_logs (id, organisation_id, action, created_at)
                        VALUES (?, ?, 'TEST_RETENTION', ?)
                        """,
                id, orgId, createdAt);
        return id;
    }
}

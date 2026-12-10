package com.consulos.audit.retention;

import com.consulos.audit.retention.dto.AuditRetentionPurgeResultDTO;
import com.consulos.audit.retention.dto.AuditRetentionSettingsDTO;
import com.consulos.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuditRetentionServiceTest {

    private static final UUID ORG_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID RUN_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Mock
    private OrganisationAuditSettingsRepository settingsRepository;
    @Mock
    private AuditRetentionRunRepository runRepository;
    @Mock
    private AuditPurgeNativeRepository purgeNativeRepository;
    @Mock
    private AuditRetentionMapper mapper;

    @InjectMocks
    private AuditRetentionService service;

    @BeforeEach
    void stubMapper() {
        when(mapper.toSettingsDto(any())).thenAnswer(invocation -> {
            OrganisationAuditSettingsEntity e = invocation.getArgument(0);
            return new AuditRetentionSettingsDTO(
                    e.getOrganisationId(),
                    e.getRetentionYears(),
                    e.getUpdatedAt(),
                    e.getUpdatedBy()
            );
        });
    }

    @Test
    void validateRetentionYears_outOfBounds_throws400() {
        assertThatThrownBy(() -> AuditRetentionService.validateRetentionYears(0))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("INVALID_RETENTION_YEARS");
                    assertThat(be.getStatus().value()).isEqualTo(400);
                });

        assertThatThrownBy(() -> AuditRetentionService.validateRetentionYears(31))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("INVALID_RETENTION_YEARS");
    }

    @Test
    void validateRetentionYears_boundsInclusive_ok() {
        AuditRetentionService.validateRetentionYears(1);
        AuditRetentionService.validateRetentionYears(30);
        AuditRetentionService.validateRetentionYears(5);
    }

    @Test
    void getSettings_missingRow_returnsDefaultFiveYears() {
        when(settingsRepository.findById(ORG_ID)).thenReturn(Optional.empty());

        AuditRetentionSettingsDTO dto = service.getSettings(ORG_ID);

        assertThat(dto.organisationId()).isEqualTo(ORG_ID);
        assertThat(dto.retentionYears()).isEqualTo(5);
        verify(settingsRepository, never()).save(any());
    }

    @Test
    void updateSettings_persistsValidatedYears() {
        when(settingsRepository.findById(ORG_ID)).thenReturn(Optional.empty());
        when(settingsRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AuditRetentionSettingsDTO dto = service.updateSettings(ORG_ID, 10, USER_ID);

        assertThat(dto.retentionYears()).isEqualTo(10);
        ArgumentCaptor<OrganisationAuditSettingsEntity> captor =
                ArgumentCaptor.forClass(OrganisationAuditSettingsEntity.class);
        verify(settingsRepository).save(captor.capture());
        assertThat(captor.getValue().getUpdatedBy()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getRetentionYears()).isEqualTo(10);
    }

    @Test
    void updateSettings_invalidYears_throwsBeforeSave() {
        assertThatThrownBy(() -> service.updateSettings(ORG_ID, 0, USER_ID))
                .isInstanceOf(BusinessException.class);

        verify(settingsRepository, never()).save(any());
    }

    @Test
    void purge_dryRun_doesNotCallSqlFunction() {
        OrganisationAuditSettingsEntity settings = new OrganisationAuditSettingsEntity();
        settings.setOrganisationId(ORG_ID);
        settings.setRetentionYears(5);
        settings.setUpdatedAt(OffsetDateTime.parse("2020-01-01T00:00:00Z"));
        when(settingsRepository.findById(ORG_ID)).thenReturn(Optional.of(settings));
        when(purgeNativeRepository.countCandidates(eq(ORG_ID), any())).thenReturn(42);
        when(runRepository.save(any())).thenAnswer(invocation -> {
            AuditRetentionRunEntity run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return run;
        });

        AuditRetentionPurgeResultDTO result = service.purge(
                ORG_ID, true, AuditRetentionTrigger.ADMIN, USER_ID);

        assertThat(result.candidatesCount()).isEqualTo(42);
        assertThat(result.deletedCount()).isEqualTo(0);
        assertThat(result.runId()).isEqualTo(RUN_ID);
        verify(purgeNativeRepository, never()).purgeViaSqlFunction(any(), any());
        verify(runRepository).save(any());
    }

    @Test
    void purge_real_callsSqlFunctionOnly() {
        OrganisationAuditSettingsEntity settings = new OrganisationAuditSettingsEntity();
        settings.setOrganisationId(ORG_ID);
        settings.setRetentionYears(5);
        settings.setUpdatedAt(OffsetDateTime.parse("2020-01-01T00:00:00Z"));
        when(settingsRepository.findById(ORG_ID)).thenReturn(Optional.of(settings));
        when(purgeNativeRepository.countCandidates(eq(ORG_ID), any())).thenReturn(3);
        when(purgeNativeRepository.purgeViaSqlFunction(eq(ORG_ID), any())).thenReturn(3);
        when(runRepository.save(any())).thenAnswer(invocation -> {
            AuditRetentionRunEntity run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return run;
        });

        AuditRetentionPurgeResultDTO result = service.purge(
                ORG_ID, false, AuditRetentionTrigger.JOB, null);

        assertThat(result.deletedCount()).isEqualTo(3);
        verify(purgeNativeRepository).purgeViaSqlFunction(eq(ORG_ID), any());
    }

    @Test
    void purge_nullOrganisation_throws() {
        assertThatThrownBy(() -> service.purge(null, false, AuditRetentionTrigger.ADMIN, USER_ID))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("INVALID_ORGANISATION");
    }
}

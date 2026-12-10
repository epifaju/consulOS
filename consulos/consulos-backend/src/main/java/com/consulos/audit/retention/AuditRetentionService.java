package com.consulos.audit.retention;

import com.consulos.audit.retention.dto.AuditRetentionPurgeResultDTO;
import com.consulos.audit.retention.dto.AuditRetentionRunDTO;
import com.consulos.audit.retention.dto.AuditRetentionSettingsDTO;
import com.consulos.common.BusinessException;
import com.consulos.common.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditRetentionService {

    public static final int DEFAULT_RETENTION_YEARS = 5;
    public static final int MIN_RETENTION_YEARS = 1;
    public static final int MAX_RETENTION_YEARS = 30;

    private final OrganisationAuditSettingsRepository settingsRepository;
    private final AuditRetentionRunRepository runRepository;
    private final AuditPurgeNativeRepository purgeNativeRepository;
    private final AuditRetentionMapper mapper;

    @Transactional(readOnly = true)
    public AuditRetentionSettingsDTO getSettings(UUID organisationId) {
        return mapper.toSettingsDto(loadOrDefault(organisationId));
    }

    @Transactional
    public AuditRetentionSettingsDTO updateSettings(UUID organisationId, int retentionYears, UUID actorUserId) {
        validateRetentionYears(retentionYears);

        OrganisationAuditSettingsEntity entity = settingsRepository.findById(organisationId)
                .orElseGet(() -> newSettings(organisationId));
        entity.setRetentionYears(retentionYears);
        entity.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        entity.setUpdatedBy(actorUserId);

        OrganisationAuditSettingsEntity saved = settingsRepository.save(entity);
        log.info("Rétention audit mise à jour: org={} years={}", organisationId, retentionYears);
        return mapper.toSettingsDto(saved);
    }

    @Transactional
    public AuditRetentionPurgeResultDTO purge(
            UUID organisationId,
            boolean dryRun,
            AuditRetentionTrigger triggeredBy,
            UUID actorUserId
    ) {
        if (organisationId == null) {
            throw new BusinessException(
                    "INVALID_ORGANISATION",
                    "organisation_id requis pour la purge audit",
                    HttpStatus.BAD_REQUEST
            );
        }

        OrganisationAuditSettingsEntity settings = loadOrDefault(organisationId);
        OffsetDateTime before = OffsetDateTime.now(ZoneOffset.UTC).minusYears(settings.getRetentionYears());

        OffsetDateTime startedAt = OffsetDateTime.now(ZoneOffset.UTC);
        int candidates = purgeNativeRepository.countCandidates(organisationId, before);
        int deleted = 0;
        if (!dryRun && candidates > 0) {
            deleted = purgeNativeRepository.purgeViaSqlFunction(organisationId, before);
        }

        AuditRetentionRunEntity run = new AuditRetentionRunEntity();
        run.setOrganisationId(organisationId);
        run.setStartedAt(startedAt);
        run.setFinishedAt(OffsetDateTime.now(ZoneOffset.UTC));
        run.setDryRun(dryRun);
        run.setCandidatesCount(candidates);
        run.setDeletedCount(deleted);
        run.setTriggeredBy(triggeredBy);
        run.setTriggeredByUserId(actorUserId);
        AuditRetentionRunEntity saved = runRepository.save(run);

        log.info(
                "Purge audit: org={} dryRun={} candidates={} deleted={} trigger={} runId={}",
                organisationId, dryRun, candidates, deleted, triggeredBy, saved.getId()
        );

        return new AuditRetentionPurgeResultDTO(candidates, deleted, saved.getId());
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditRetentionRunDTO> listRuns(UUID organisationId, Pageable pageable) {
        return PageResponse.from(
                runRepository.findByOrganisationId(organisationId, pageable).map(mapper::toRunDto)
        );
    }

    static void validateRetentionYears(int retentionYears) {
        if (retentionYears < MIN_RETENTION_YEARS || retentionYears > MAX_RETENTION_YEARS) {
            throw new BusinessException(
                    "INVALID_RETENTION_YEARS",
                    "retentionYears doit être entre " + MIN_RETENTION_YEARS + " et " + MAX_RETENTION_YEARS,
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private OrganisationAuditSettingsEntity loadOrDefault(UUID organisationId) {
        return settingsRepository.findById(organisationId)
                .orElseGet(() -> {
                    OrganisationAuditSettingsEntity defaults = newSettings(organisationId);
                    return defaults;
                });
    }

    private static OrganisationAuditSettingsEntity newSettings(UUID organisationId) {
        OrganisationAuditSettingsEntity entity = new OrganisationAuditSettingsEntity();
        entity.setOrganisationId(organisationId);
        entity.setRetentionYears(DEFAULT_RETENTION_YEARS);
        entity.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        entity.setUpdatedBy(null);
        return entity;
    }
}

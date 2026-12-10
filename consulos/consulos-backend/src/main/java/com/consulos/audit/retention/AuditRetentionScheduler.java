package com.consulos.audit.retention;

import com.consulos.auth.entity.OrganisationEntity;
import com.consulos.auth.repository.OrganisationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuditRetentionScheduler {

    private final AuditRetentionService auditRetentionService;
    private final OrganisationRepository organisationRepository;

    @Scheduled(cron = "0 30 2 * * *")
    public void runDailyPurge() {
        log.info("Démarrage job quotidien de purge audit (rétention)");
        List<OrganisationEntity> organisations = organisationRepository.findAll();
        for (OrganisationEntity organisation : organisations) {
            if (Boolean.FALSE.equals(organisation.getActif())) {
                continue;
            }
            try {
                // Appel via bean Spring → @Transactional de purge() s'applique
                auditRetentionService.purge(
                        organisation.getId(), false, AuditRetentionTrigger.JOB, null);
            } catch (Exception ex) {
                log.warn("Échec purge audit planifiée pour org={}: {}", organisation.getId(), ex.getMessage());
            }
        }
        log.info("Job quotidien de purge audit terminé");
    }
}

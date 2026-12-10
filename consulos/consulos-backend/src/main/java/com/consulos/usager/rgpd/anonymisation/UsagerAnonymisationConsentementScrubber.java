package com.consulos.usager.rgpd.anonymisation;

import com.consulos.usager.consentement.UsagerConsentementEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Nullifie les commentaires des consentements lors de l'anonymisation RGPD usager.
 * Conserve type / décision / canal (métadonnées non personnelles).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UsagerAnonymisationConsentementScrubber {

    private final UsagerAnonymisationConsentementRepository consentementRepository;

    public void scrubCommentaires(UUID usagerId, UUID organisationId) {
        List<UsagerConsentementEntity> consentements =
                consentementRepository.findAllByOrganisationAndUsager(organisationId, usagerId);
        for (UsagerConsentementEntity consentement : consentements) {
            if (consentement.getCommentaire() == null) {
                continue;
            }
            consentement.setCommentaire(null);
            consentementRepository.save(consentement);
        }
        if (!consentements.isEmpty()) {
            log.info(
                    "Commentaires consentements scrubbés: usagerId={} org={} count={}",
                    usagerId,
                    organisationId,
                    consentements.size()
            );
        }
    }
}

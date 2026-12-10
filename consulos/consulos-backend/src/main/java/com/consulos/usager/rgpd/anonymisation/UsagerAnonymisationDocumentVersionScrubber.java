package com.consulos.usager.rgpd.anonymisation;

import com.consulos.document.version.DocumentVersionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Scrub des métadonnées des versions documentaires + collecte des chemins MinIO
 * lors de l'anonymisation RGPD usager.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UsagerAnonymisationDocumentVersionScrubber {

    private final UsagerAnonymisationDocumentVersionRepository versionRepository;

    /**
     * Nullifie les noms des versions et renvoie les clés MinIO à supprimer after-commit.
     */
    public List<String> scrubAndCollectStoragePaths(UUID usagerId, UUID organisationId) {
        List<DocumentVersionEntity> versions =
                versionRepository.findAllByOrganisationAndUsagerDocuments(organisationId, usagerId);
        List<String> paths = new ArrayList<>();
        for (DocumentVersionEntity version : versions) {
            version.setNomOriginal(UsagerAnonymisationService.ANONYMISED_LABEL);
            version.setNomFichier(UsagerAnonymisationService.ANONYMISED_LABEL);
            versionRepository.save(version);
            if (StringUtils.hasText(version.getCheminStockage())) {
                paths.add(version.getCheminStockage());
            }
        }
        if (!versions.isEmpty()) {
            log.info(
                    "Versions documents scrubbées: usagerId={} org={} count={}",
                    usagerId,
                    organisationId,
                    versions.size()
            );
        }
        return paths;
    }
}

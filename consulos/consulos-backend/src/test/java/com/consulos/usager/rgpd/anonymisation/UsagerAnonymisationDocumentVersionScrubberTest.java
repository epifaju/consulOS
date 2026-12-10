package com.consulos.usager.rgpd.anonymisation;

import com.consulos.document.version.DocumentVersionEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsagerAnonymisationDocumentVersionScrubberTest {

    @Mock
    private UsagerAnonymisationDocumentVersionRepository versionRepository;

    @InjectMocks
    private UsagerAnonymisationDocumentVersionScrubber scrubber;

    @Test
    void scrubAndCollectStoragePaths_anonymisesNamesAndReturnsKeys() {
        UUID orgId = UUID.randomUUID();
        UUID usagerId = UUID.randomUUID();
        DocumentVersionEntity version = new DocumentVersionEntity();
        version.setNomOriginal("passeport.pdf");
        version.setNomFichier("passeport-stored.pdf");
        version.setCheminStockage("orgs/x/v1.pdf");

        when(versionRepository.findAllByOrganisationAndUsagerDocuments(orgId, usagerId))
                .thenReturn(List.of(version));
        when(versionRepository.save(any(DocumentVersionEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        List<String> paths = scrubber.scrubAndCollectStoragePaths(usagerId, orgId);

        assertThat(paths).containsExactly("orgs/x/v1.pdf");
        assertThat(version.getNomOriginal()).isEqualTo("ANONYMISE");
        assertThat(version.getNomFichier()).isEqualTo("ANONYMISE");
        verify(versionRepository).save(version);
    }
}

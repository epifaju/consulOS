package com.consulos.usager.rgpd.anonymisation;

import com.consulos.usager.consentement.UsagerConsentementEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsagerAnonymisationConsentementScrubberTest {

    @Mock
    private UsagerAnonymisationConsentementRepository consentementRepository;

    @InjectMocks
    private UsagerAnonymisationConsentementScrubber scrubber;

    @Test
    void scrubCommentaires_nullifiesCommentairesForUsagerOrg() {
        UUID organisationId = UUID.randomUUID();
        UUID usagerId = UUID.randomUUID();

        UsagerConsentementEntity withComment = new UsagerConsentementEntity();
        withComment.setId(UUID.randomUUID());
        withComment.setOrganisationId(organisationId);
        withComment.setUsagerId(usagerId);
        withComment.setCommentaire("Demande orale de l'intéressé");

        UsagerConsentementEntity alreadyNull = new UsagerConsentementEntity();
        alreadyNull.setId(UUID.randomUUID());
        alreadyNull.setOrganisationId(organisationId);
        alreadyNull.setUsagerId(usagerId);
        alreadyNull.setCommentaire(null);

        when(consentementRepository.findAllByOrganisationAndUsager(organisationId, usagerId))
                .thenReturn(List.of(withComment, alreadyNull));

        scrubber.scrubCommentaires(usagerId, organisationId);

        assertThat(withComment.getCommentaire()).isNull();
        verify(consentementRepository).save(withComment);
    }
}

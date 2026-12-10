package com.consulos.usager.consentement;

import com.consulos.common.BusinessException;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import com.consulos.usager.consentement.dto.ConsentementCreateDTO;
import com.consulos.usager.consentement.dto.ConsentementDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsagerConsentementServiceTest {

    @Mock
    private UsagerRepository usagerRepository;
    @Mock
    private UsagerConsentementRepository consentementRepository;
    @Mock
    private UsagerConsentementMapper consentementMapper;

    @InjectMocks
    private UsagerConsentementService service;

    private UUID organisationId;
    private UUID otherOrganisationId;
    private UUID usagerId;
    private UUID actorUserId;
    private UsagerEntity usager;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
        otherOrganisationId = UUID.randomUUID();
        usagerId = UUID.randomUUID();
        actorUserId = UUID.randomUUID();

        usager = new UsagerEntity();
        usager.setId(usagerId);
        usager.setOrganisationId(organisationId);
        usager.setNom("Camara");
        usager.setPrenom("Mamadou");
    }

    @Test
    void enregistrer_ok_appendsConsentement() {
        ConsentementCreateDTO dto = new ConsentementCreateDTO(
                TypeConsentement.TRAITEMENT_DONNEES_PERSONNELLES,
                ConsentementDecision.ACCORD,
                null,
                ConsentementCanal.GUICHET,
                "Accord oral"
        );
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));
        when(consentementRepository.save(any(UsagerConsentementEntity.class))).thenAnswer(inv -> {
            UsagerConsentementEntity e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            e.setCreatedAt(LocalDateTime.now());
            return e;
        });
        when(consentementMapper.toDto(any())).thenAnswer(inv -> {
            UsagerConsentementEntity e = inv.getArgument(0);
            return new ConsentementDTO(
                    e.getId(),
                    e.getUsagerId(),
                    e.getTypeConsentement(),
                    e.getDecision(),
                    e.getConsentementAt(),
                    e.getCreatedBy(),
                    e.getCanal(),
                    e.getCommentaire(),
                    e.getCreatedAt()
            );
        });

        ConsentementDTO result = service.enregistrer(usagerId, dto, organisationId, actorUserId);

        assertThat(result.usagerId()).isEqualTo(usagerId);
        assertThat(result.typeConsentement()).isEqualTo(TypeConsentement.TRAITEMENT_DONNEES_PERSONNELLES);
        assertThat(result.decision()).isEqualTo(ConsentementDecision.ACCORD);
        assertThat(result.enregistreParUserId()).isEqualTo(actorUserId);
        assertThat(result.consentementAt()).isNotNull();

        ArgumentCaptor<UsagerConsentementEntity> captor = ArgumentCaptor.forClass(UsagerConsentementEntity.class);
        verify(consentementRepository).save(captor.capture());
        assertThat(captor.getValue().getOrganisationId()).isEqualTo(organisationId);
        assertThat(captor.getValue().getCanal()).isEqualTo(ConsentementCanal.GUICHET);
    }

    @Test
    void enregistrer_anonymised_throws409() {
        usager.setAnonymiseAt(OffsetDateTime.now());
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> service.enregistrer(
                usagerId,
                new ConsentementCreateDTO(
                        TypeConsentement.CONTACT_EMAIL_SMS,
                        ConsentementDecision.REVOCATION,
                        null,
                        null,
                        null
                ),
                organisationId,
                actorUserId
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("USAGER_ANONYMISE_IMMUTABLE");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                });

        verify(consentementRepository, never()).save(any());
    }

    @Test
    void enregistrer_crossTenant_throws404() {
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> service.enregistrer(
                usagerId,
                new ConsentementCreateDTO(
                        TypeConsentement.CONSERVATION_PIECES,
                        ConsentementDecision.ACCORD,
                        null,
                        ConsentementCanal.EMAIL,
                        null
                ),
                otherOrganisationId,
                actorUserId
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("USAGER_NOT_FOUND"));

        verify(consentementRepository, never()).save(any());
    }

    @Test
    void list_returnsMappedConsentements() {
        UsagerConsentementEntity entity = new UsagerConsentementEntity();
        entity.setId(UUID.randomUUID());
        entity.setUsagerId(usagerId);
        entity.setTypeConsentement(TypeConsentement.CONTACT_EMAIL_SMS);
        entity.setDecision(ConsentementDecision.ACCORD);
        entity.setConsentementAt(OffsetDateTime.parse("2026-01-01T10:00:00Z"));
        entity.setCreatedBy(actorUserId);
        entity.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));
        when(consentementRepository.findByOrganisationIdAndUsagerIdOrderByConsentementAtDescCreatedAtDesc(
                organisationId, usagerId)).thenReturn(List.of(entity));
        when(consentementMapper.toDto(entity)).thenReturn(new ConsentementDTO(
                entity.getId(),
                usagerId,
                TypeConsentement.CONTACT_EMAIL_SMS,
                ConsentementDecision.ACCORD,
                entity.getConsentementAt(),
                actorUserId,
                null,
                null,
                entity.getCreatedAt()
        ));

        List<ConsentementDTO> result = service.list(usagerId, organisationId);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().typeConsentement()).isEqualTo(TypeConsentement.CONTACT_EMAIL_SMS);
    }
}

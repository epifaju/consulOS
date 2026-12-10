package com.consulos.partners.exchange;

import com.consulos.common.BusinessException;
import com.consulos.common.PageResponse;
import com.consulos.dossier.DossierEntity;
import com.consulos.dossier.DossierRepository;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartnerExchangeServiceTest {

    @Mock
    private PartnerExchangeRepository partnerExchangeRepository;
    @Mock
    private PartnerExchangeMapper partnerExchangeMapper;
    @Mock
    private DossierRepository dossierRepository;
    @Mock
    private UsagerRepository usagerRepository;

    @InjectMocks
    private PartnerExchangeService service;

    private UUID organisationId;
    private UUID otherOrgId;
    private UUID dossierId;
    private UUID exchangeId;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
        otherOrgId = UUID.randomUUID();
        dossierId = UUID.randomUUID();
        exchangeId = UUID.randomUUID();
    }

    @Test
    void getById_otherTenant_throwsNotFound() {
        when(partnerExchangeRepository.findByIdAndOrganisationId(exchangeId, organisationId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(exchangeId, organisationId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("PARTNER_EXCHANGE_NOT_FOUND"));
    }

    @Test
    void listByDossier_ok() {
        when(dossierRepository.findByIdAndOrganisationIdAndActifTrue(dossierId, organisationId))
                .thenReturn(Optional.of(new DossierEntity()));

        PartnerExchangeEntity entity = new PartnerExchangeEntity();
        entity.setId(exchangeId);
        entity.setOrganisationId(organisationId);
        entity.setDossierId(dossierId);
        entity.setPartner(Partner.OFPRA);
        entity.setStatus(PartnerExchangeStatus.FOUND);

        Pageable pageable = PageRequest.of(0, 10);
        when(partnerExchangeRepository.findByOrganisationIdAndDossierIdOrderByCreatedAtDesc(
                organisationId, dossierId, pageable
        )).thenReturn(new PageImpl<>(List.of(entity), pageable, 1));

        PartnerExchangeDTO dto = new PartnerExchangeDTO(
                exchangeId, organisationId, dossierId, Partner.OFPRA,
                PartnerExchangeDirection.OUTBOUND, "fp", PartnerExchangeStatus.FOUND,
                "STUB_OK", "ok", LocalDateTime.now(), UUID.randomUUID()
        );
        when(partnerExchangeMapper.toDto(entity)).thenReturn(dto);

        PageResponse<PartnerExchangeDTO> page = service.listByDossier(dossierId, organisationId, pageable);
        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().partner()).isEqualTo(Partner.OFPRA);
    }

    @Test
    void requireUsager_wrongOrg_throws() {
        UsagerEntity usager = new UsagerEntity();
        usager.setOrganisationId(otherOrgId);
        usager.setActif(true);
        UUID usagerId = UUID.randomUUID();
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> service.requireUsager(usagerId, organisationId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("USAGER_NOT_FOUND"));
    }

    @Test
    void createOutbound_persistsPending() {
        UUID actor = UUID.randomUUID();
        when(partnerExchangeRepository.save(any(PartnerExchangeEntity.class))).thenAnswer(inv -> {
            PartnerExchangeEntity e = inv.getArgument(0);
            e.setId(exchangeId);
            return e;
        });

        PartnerExchangeEntity saved = service.createOutbound(
                organisationId, actor, dossierId, Partner.DGFIP, "fingerprint"
        );

        assertThat(saved.getId()).isEqualTo(exchangeId);
        assertThat(saved.getPartner()).isEqualTo(Partner.DGFIP);
        assertThat(saved.getStatus()).isEqualTo(PartnerExchangeStatus.PENDING);
        assertThat(saved.getDirection()).isEqualTo(PartnerExchangeDirection.OUTBOUND);
        verify(partnerExchangeRepository).save(any(PartnerExchangeEntity.class));
    }
}

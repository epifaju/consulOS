package com.consulos.partners.dgfip;

import com.consulos.common.BusinessException;
import com.consulos.dossier.DossierEntity;
import com.consulos.partners.PartnersProperties;
import com.consulos.partners.dgfip.dto.DgfipConsultationRequestDTO;
import com.consulos.partners.exchange.Partner;
import com.consulos.partners.exchange.PartnerExchangeEntity;
import com.consulos.partners.exchange.PartnerExchangeService;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import com.consulos.usager.UsagerEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DgfipConsultationServiceTest {

    @Mock
    private PartnersProperties partnersProperties;
    @Mock
    private DgfipClient dgfipClient;
    @Mock
    private PartnerExchangeService partnerExchangeService;

    @InjectMocks
    private DgfipConsultationService service;

    private UUID organisationId;
    private UUID actorUserId;
    private UUID dossierId;
    private UUID usagerId;
    private PartnersProperties.PartnerEndpoint dgfipEndpoint;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
        actorUserId = UUID.randomUUID();
        dossierId = UUID.randomUUID();
        usagerId = UUID.randomUUID();
        dgfipEndpoint = new PartnersProperties.PartnerEndpoint();
        dgfipEndpoint.setEnabled(true);
        when(partnersProperties.getDgfip()).thenReturn(dgfipEndpoint);
    }

    @Test
    void consult_ok_completesFound() {
        DgfipConsultationRequestDTO request = new DgfipConsultationRequestDTO(
                dossierId, "12", "2024", usagerId
        );
        DossierEntity dossier = new DossierEntity();
        dossier.setUsagerId(usagerId);
        when(partnerExchangeService.requireDossier(dossierId, organisationId)).thenReturn(dossier);
        when(partnerExchangeService.requireUsager(usagerId, organisationId)).thenReturn(new UsagerEntity());

        PartnerExchangeEntity pending = new PartnerExchangeEntity();
        pending.setId(UUID.randomUUID());
        when(partnerExchangeService.createOutbound(
                eq(organisationId), eq(actorUserId), eq(dossierId), eq(Partner.DGFIP), any()
        )).thenReturn(pending);
        when(dgfipClient.consult(dossierId, usagerId, "12", "2024"))
                .thenReturn(new DgfipConsultationResult(PartnerExchangeStatus.FOUND, "STUB_OK", "ok"));

        PartnerExchangeDTO dto = new PartnerExchangeDTO(
                pending.getId(), organisationId, dossierId, Partner.DGFIP,
                com.consulos.partners.exchange.PartnerExchangeDirection.OUTBOUND,
                "fp", PartnerExchangeStatus.FOUND, "STUB_OK", "ok",
                LocalDateTime.now(), actorUserId
        );
        when(partnerExchangeService.complete(
                eq(pending),
                eq(PartnerExchangeStatus.FOUND),
                eq("STUB_OK"),
                eq("ok"),
                eq(actorUserId)
        )).thenReturn(dto);

        PartnerExchangeDTO result = service.consult(request, organisationId, actorUserId);

        assertThat(result.status()).isEqualTo(PartnerExchangeStatus.FOUND);
    }

    @Test
    void consult_whenUsagerMismatch_throwsBeforeOutbound() {
        UUID otherUsagerId = UUID.randomUUID();
        DgfipConsultationRequestDTO request = new DgfipConsultationRequestDTO(
                dossierId, "12", "2024", otherUsagerId
        );
        DossierEntity dossier = new DossierEntity();
        dossier.setUsagerId(usagerId);
        when(partnerExchangeService.requireDossier(dossierId, organisationId)).thenReturn(dossier);
        when(partnerExchangeService.requireUsager(otherUsagerId, organisationId)).thenReturn(new UsagerEntity());

        assertThatThrownBy(() -> service.consult(request, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("PARTNER_USAGER_MISMATCH");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });

        verify(partnerExchangeService, never()).createOutbound(any(), any(), any(), any(), any());
        verify(dgfipClient, never()).consult(any(), any(), any(), any());
    }
}

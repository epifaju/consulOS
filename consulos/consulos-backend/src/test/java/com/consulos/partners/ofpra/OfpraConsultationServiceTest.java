package com.consulos.partners.ofpra;

import com.consulos.common.BusinessException;
import com.consulos.dossier.DossierEntity;
import com.consulos.partners.PartnersProperties;
import com.consulos.partners.exchange.Partner;
import com.consulos.partners.exchange.PartnerExchangeEntity;
import com.consulos.partners.exchange.PartnerExchangeService;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import com.consulos.partners.ofpra.dto.OfpraConsultationRequestDTO;
import com.consulos.usager.UsagerEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class OfpraConsultationServiceTest {

    @Mock
    private PartnersProperties partnersProperties;
    @Mock
    private OfpraClient ofpraClient;
    @Mock
    private PartnerExchangeService partnerExchangeService;

    @InjectMocks
    private OfpraConsultationService service;

    private UUID organisationId;
    private UUID actorUserId;
    private UUID dossierId;
    private UUID usagerId;
    private PartnersProperties.PartnerEndpoint ofpraEndpoint;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
        actorUserId = UUID.randomUUID();
        dossierId = UUID.randomUUID();
        usagerId = UUID.randomUUID();
        ofpraEndpoint = new PartnersProperties.PartnerEndpoint();
        ofpraEndpoint.setEnabled(true);
        when(partnersProperties.getOfpra()).thenReturn(ofpraEndpoint);
    }

    @Test
    void consult_whenDisabled_throws() {
        ofpraEndpoint.setEnabled(false);
        OfpraConsultationRequestDTO request = new OfpraConsultationRequestDTO(dossierId, "R1", usagerId);

        assertThatThrownBy(() -> service.consult(request, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("PARTNER_OFPRA_DISABLED"));

        verify(partnerExchangeService, never()).createOutbound(any(), any(), any(), any(), any());
    }

    @Test
    void consult_stubOk_completesFound() {
        OfpraConsultationRequestDTO request = new OfpraConsultationRequestDTO(dossierId, "R1", usagerId);
        DossierEntity dossier = new DossierEntity();
        dossier.setUsagerId(usagerId);
        when(partnerExchangeService.requireDossier(dossierId, organisationId)).thenReturn(dossier);
        when(partnerExchangeService.requireUsager(usagerId, organisationId)).thenReturn(new UsagerEntity());

        PartnerExchangeEntity pending = new PartnerExchangeEntity();
        pending.setId(UUID.randomUUID());
        pending.setOrganisationId(organisationId);
        pending.setDossierId(dossierId);
        pending.setPartner(Partner.OFPRA);
        pending.setStatus(PartnerExchangeStatus.PENDING);

        when(partnerExchangeService.createOutbound(eq(organisationId), eq(actorUserId), eq(dossierId), eq(Partner.OFPRA), any()))
                .thenReturn(pending);
        when(ofpraClient.consult(dossierId, usagerId, "R1"))
                .thenReturn(new OfpraConsultationResult(PartnerExchangeStatus.FOUND, "STUB_OK", "ok"));

        PartnerExchangeDTO dto = new PartnerExchangeDTO(
                pending.getId(), organisationId, dossierId, Partner.OFPRA,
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
        ArgumentCaptor<String> fpCaptor = ArgumentCaptor.forClass(String.class);
        verify(partnerExchangeService).createOutbound(
                eq(organisationId), eq(actorUserId), eq(dossierId), eq(Partner.OFPRA), fpCaptor.capture()
        );
        assertThat(fpCaptor.getValue()).hasSize(64);
    }

    @Test
    void consult_whenUsagerMismatch_throwsBeforeOutbound() {
        UUID otherUsagerId = UUID.randomUUID();
        OfpraConsultationRequestDTO request = new OfpraConsultationRequestDTO(dossierId, "R1", otherUsagerId);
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
        verify(ofpraClient, never()).consult(any(), any(), any());
    }

    @Test
    void consult_clientMisconfigured_failsAndRethrows() {
        OfpraConsultationRequestDTO request = new OfpraConsultationRequestDTO(dossierId, null, usagerId);
        DossierEntity dossier = new DossierEntity();
        dossier.setUsagerId(usagerId);
        when(partnerExchangeService.requireDossier(dossierId, organisationId)).thenReturn(dossier);
        when(partnerExchangeService.requireUsager(usagerId, organisationId)).thenReturn(new UsagerEntity());

        PartnerExchangeEntity pending = new PartnerExchangeEntity();
        pending.setId(UUID.randomUUID());
        when(partnerExchangeService.createOutbound(any(), any(), any(), any(), any())).thenReturn(pending);
        when(ofpraClient.consult(any(), any(), any()))
                .thenThrow(new BusinessException("PARTNER_MISCONFIGURED", "bad", HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> service.consult(request, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("PARTNER_MISCONFIGURED"));

        verify(partnerExchangeService).fail(
                eq(pending),
                eq(PartnerExchangeStatus.ERROR),
                eq("PARTNER_MISCONFIGURED"),
                eq("bad"),
                eq(actorUserId)
        );
    }
}

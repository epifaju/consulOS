package com.consulos.partners;

import com.consulos.common.PageResponse;
import com.consulos.partners.dgfip.DgfipConsultationController;
import com.consulos.partners.dgfip.DgfipConsultationService;
import com.consulos.partners.exchange.DossierPartnerExchangeController;
import com.consulos.partners.exchange.Partner;
import com.consulos.partners.exchange.PartnerExchangeController;
import com.consulos.partners.exchange.PartnerExchangeDirection;
import com.consulos.partners.exchange.PartnerExchangeService;
import com.consulos.partners.exchange.PartnerExchangeStatus;
import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import com.consulos.partners.ofpra.OfpraConsultationController;
import com.consulos.partners.ofpra.OfpraConsultationService;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = {
        PartnersStatusController.class,
        OfpraConsultationController.class,
        DgfipConsultationController.class,
        PartnerExchangeController.class,
        DossierPartnerExchangeController.class
})
@TestPropertySource(properties = {
        "consulos.partners.enabled=true",
        "consulos.partners.provider=stub"
})
class PartnersControllersWebMvcTest {

    private static final UUID ACTOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ORG_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID DOSSIER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID USAGER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID EXCHANGE_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartnersProperties partnersProperties;
    @MockBean
    private OfpraConsultationService ofpraConsultationService;
    @MockBean
    private DgfipConsultationService dgfipConsultationService;
    @MockBean
    private PartnerExchangeService partnerExchangeService;

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void status_asAdmin_returns200() throws Exception {
        PartnersProperties.PartnerEndpoint ofpra = new PartnersProperties.PartnerEndpoint();
        ofpra.setEnabled(true);
        PartnersProperties.PartnerEndpoint dgfip = new PartnersProperties.PartnerEndpoint();
        dgfip.setEnabled(false);
        when(partnersProperties.isEnabled()).thenReturn(true);
        when(partnersProperties.getProvider()).thenReturn("stub");
        when(partnersProperties.getOfpra()).thenReturn(ofpra);
        when(partnersProperties.getDgfip()).thenReturn(dgfip);

        mockMvc.perform(get("/partners/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.provider").value("stub"))
                .andExpect(jsonPath("$.data.ofpra.enabled").value(true))
                .andExpect(jsonPath("$.data.dgfip.enabled").value(false));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void status_asAgent_returns403() throws Exception {
        mockMvc.perform(get("/partners/status"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void ofpraConsult_asAccueil_returns403() throws Exception {
        mockMvc.perform(post("/partners/ofpra/consultations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dossierId":"%s","usagerId":"%s","referenceExterne":"R1"}
                                """.formatted(DOSSIER_ID, USAGER_ID)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void dgfipConsult_asCaissier_returns403() throws Exception {
        mockMvc.perform(post("/partners/dgfip/consultations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dossierId":"%s","usagerId":"%s","identifiantFiscal":"12","periode":"2024"}
                                """.formatted(DOSSIER_ID, USAGER_ID)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void ofpraConsult_asAgent_returns200() throws Exception {
        when(ofpraConsultationService.consult(any(), eq(ORG_ID), eq(ACTOR_ID))).thenReturn(sampleDto(Partner.OFPRA));

        mockMvc.perform(post("/partners/ofpra/consultations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dossierId":"%s","usagerId":"%s","referenceExterne":"R1"}
                                """.formatted(DOSSIER_ID, USAGER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(EXCHANGE_ID.toString()))
                .andExpect(jsonPath("$.data.partner").value("OFPRA"))
                .andExpect(jsonPath("$.data.status").value("FOUND"))
                .andExpect(jsonPath("$.data.direction").value("OUTBOUND"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void dgfipConsult_asSuperviseur_returns200() throws Exception {
        when(dgfipConsultationService.consult(any(), eq(ORG_ID), eq(ACTOR_ID))).thenReturn(sampleDto(Partner.DGFIP));

        mockMvc.perform(post("/partners/dgfip/consultations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dossierId":"%s","usagerId":"%s","identifiantFiscal":"12","periode":"2024"}
                                """.formatted(DOSSIER_ID, USAGER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.partner").value("DGFIP"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void getExchange_asAgent_returns200() throws Exception {
        when(partnerExchangeService.getById(EXCHANGE_ID, ORG_ID)).thenReturn(sampleDto(Partner.OFPRA));

        mockMvc.perform(get("/partners/exchanges/{id}", EXCHANGE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.requestFingerprint").value("fp"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void getExchange_asAccueil_returns403() throws Exception {
        mockMvc.perform(get("/partners/exchanges/{id}", EXCHANGE_ID))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void listByDossier_asAgent_returns200() throws Exception {
        PageResponse<PartnerExchangeDTO> page = new PageResponse<>(
                List.of(sampleDto(Partner.OFPRA)), 1, 1, 0, 20, true, true
        );
        when(partnerExchangeService.listByDossier(eq(DOSSIER_ID), eq(ORG_ID), any())).thenReturn(page);

        mockMvc.perform(get("/dossiers/{dossierId}/partner-exchanges", DOSSIER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(EXCHANGE_ID.toString()))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void listByDossier_asCaissier_returns403() throws Exception {
        mockMvc.perform(get("/dossiers/{dossierId}/partner-exchanges", DOSSIER_ID))
                .andExpect(status().isForbidden());
    }

    private static PartnerExchangeDTO sampleDto(Partner partner) {
        return new PartnerExchangeDTO(
                EXCHANGE_ID,
                ORG_ID,
                DOSSIER_ID,
                partner,
                PartnerExchangeDirection.OUTBOUND,
                "fp",
                PartnerExchangeStatus.FOUND,
                "STUB_OK",
                "Stub OK",
                LocalDateTime.of(2026, 3, 10, 10, 0),
                ACTOR_ID
        );
    }
}

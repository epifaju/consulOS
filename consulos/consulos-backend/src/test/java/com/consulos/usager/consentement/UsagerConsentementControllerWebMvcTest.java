package com.consulos.usager.consentement;

import com.consulos.common.BusinessException;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import com.consulos.usager.consentement.dto.ConsentementDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = UsagerConsentementController.class)
class UsagerConsentementControllerWebMvcTest {

    private static final UUID USAGER_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final UUID ACTOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CONSENT_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsagerConsentementService consentementService;

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void post_asAgent_returns200() throws Exception {
        when(consentementService.enregistrer(eq(USAGER_ID), any(), any(UUID.class), eq(ACTOR_ID)))
                .thenReturn(sampleDto());

        mockMvc.perform(post("/usagers/{id}/consentements", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "typeConsentement":"TRAITEMENT_DONNEES_PERSONNELLES",
                                  "decision":"ACCORD",
                                  "canal":"GUICHET",
                                  "commentaire":"Accord guichet"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(CONSENT_ID.toString()))
                .andExpect(jsonPath("$.data.typeConsentement").value("TRAITEMENT_DONNEES_PERSONNELLES"))
                .andExpect(jsonPath("$.data.decision").value("ACCORD"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void post_asCaissier_returns403() throws Exception {
        mockMvc.perform(post("/usagers/{id}/consentements", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "typeConsentement":"TRAITEMENT_DONNEES_PERSONNELLES",
                                  "decision":"ACCORD"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void post_missingDecision_returns400() throws Exception {
        mockMvc.perform(post("/usagers/{id}/consentements", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "typeConsentement":"TRAITEMENT_DONNEES_PERSONNELLES"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void post_crossTenant_returns404() throws Exception {
        when(consentementService.enregistrer(any(), any(), any(), any()))
                .thenThrow(new BusinessException("USAGER_NOT_FOUND", "Usager introuvable", HttpStatus.NOT_FOUND));

        mockMvc.perform(post("/usagers/{id}/consentements", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "typeConsentement":"CONSERVATION_PIECES",
                                  "decision":"ACCORD"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("USAGER_NOT_FOUND"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void post_anonymised_returns409() throws Exception {
        when(consentementService.enregistrer(any(), any(), any(), any()))
                .thenThrow(new BusinessException(
                        "USAGER_ANONYMISE_IMMUTABLE",
                        "Usager anonymisé : modification interdite",
                        HttpStatus.CONFLICT));

        mockMvc.perform(post("/usagers/{id}/consentements", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "typeConsentement":"CONTACT_EMAIL_SMS",
                                  "decision":"REVOCATION"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("USAGER_ANONYMISE_IMMUTABLE"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void get_asSuperviseur_returns200() throws Exception {
        when(consentementService.list(eq(USAGER_ID), any(UUID.class))).thenReturn(List.of(sampleDto()));

        mockMvc.perform(get("/usagers/{id}/consentements", USAGER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(CONSENT_ID.toString()));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void get_asCaissier_returns403() throws Exception {
        mockMvc.perform(get("/usagers/{id}/consentements", USAGER_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    private static ConsentementDTO sampleDto() {
        return new ConsentementDTO(
                CONSENT_ID,
                USAGER_ID,
                TypeConsentement.TRAITEMENT_DONNEES_PERSONNELLES,
                ConsentementDecision.ACCORD,
                OffsetDateTime.parse("2026-03-10T12:00:00Z"),
                ACTOR_ID,
                ConsentementCanal.GUICHET,
                "Accord guichet",
                LocalDateTime.of(2026, 3, 10, 12, 0)
        );
    }
}

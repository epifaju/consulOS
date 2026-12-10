package com.consulos.usager.rgpd.anonymisation;

import com.consulos.common.BusinessException;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationDTO;
import com.consulos.usager.rgpd.anonymisation.dto.UsagerAnonymisationStatusDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = UsagerAnonymisationController.class)
class UsagerAnonymisationControllerWebMvcTest {

    private static final UUID USAGER_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final UUID ACTOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsagerAnonymisationService anonymisationService;

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void anonymiser_asAdmin_returns200() throws Exception {
        OffsetDateTime at = OffsetDateTime.parse("2026-03-10T12:00:00Z");
        when(anonymisationService.anonymiser(
                eq(USAGER_ID),
                eq("Demande écrite de l'intéressé"),
                any(UUID.class),
                eq(ACTOR_ID)
        )).thenReturn(new UsagerAnonymisationDTO(
                USAGER_ID,
                "GNB-2026-00001",
                at,
                ACTOR_ID,
                "Demande écrite de l'intéressé",
                true
        ));

        mockMvc.perform(post("/usagers/{id}/anonymiser", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motif":"Demande écrite de l'intéressé"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.usagerId").value(USAGER_ID.toString()))
                .andExpect(jsonPath("$.data.dejaAnonymise").value(true))
                .andExpect(jsonPath("$.data.motif").value("Demande écrite de l'intéressé"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void anonymiser_asAgent_returns403() throws Exception {
        mockMvc.perform(post("/usagers/{id}/anonymiser", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motif":"Demande écrite de l'intéressé"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void anonymiser_shortMotif_returns400() throws Exception {
        mockMvc.perform(post("/usagers/{id}/anonymiser", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motif":"tropcourt"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void anonymiser_alreadyAnonymised_returns409() throws Exception {
        when(anonymisationService.anonymiser(any(), any(), any(), any()))
                .thenThrow(new BusinessException(
                        "USAGER_DEJA_ANONYMISE",
                        "Usager déjà anonymisé",
                        HttpStatus.CONFLICT));

        mockMvc.perform(post("/usagers/{id}/anonymiser", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motif":"Demande écrite de l'intéressé"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("USAGER_DEJA_ANONYMISE"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void anonymiser_crossTenant_returns404() throws Exception {
        when(anonymisationService.anonymiser(any(), any(), any(), any()))
                .thenThrow(new BusinessException(
                        "USAGER_NOT_FOUND",
                        "Usager introuvable",
                        HttpStatus.NOT_FOUND));

        mockMvc.perform(post("/usagers/{id}/anonymiser", USAGER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motif":"Demande écrite de l'intéressé"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("USAGER_NOT_FOUND"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void status_asSuperviseur_returns200() throws Exception {
        when(anonymisationService.status(eq(USAGER_ID), any(UUID.class)))
                .thenReturn(new UsagerAnonymisationStatusDTO(
                        USAGER_ID,
                        "GNB-2026-00001",
                        null,
                        null,
                        null,
                        false
                ));

        mockMvc.perform(get("/usagers/{id}/anonymisation", USAGER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dejaAnonymise").value(false))
                .andExpect(jsonPath("$.data.numero").value("GNB-2026-00001"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void status_asAgent_returns403() throws Exception {
        mockMvc.perform(get("/usagers/{id}/anonymisation", USAGER_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }
}

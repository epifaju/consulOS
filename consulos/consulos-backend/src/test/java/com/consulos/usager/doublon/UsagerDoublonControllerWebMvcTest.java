package com.consulos.usager.doublon;

import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import com.consulos.usager.TypeUsager;
import com.consulos.usager.UsagerController;
import com.consulos.usager.UsagerService;
import com.consulos.usager.dto.DoublonGroupDTO;
import com.consulos.usager.dto.UsagerSummaryDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = UsagerController.class)
class UsagerDoublonControllerWebMvcTest {

    private static final UUID USAGER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsagerService usagerService;

    @MockBean
    private UsagerDoublonAvanceService usagerDoublonAvanceService;

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void doublons_withAdvancedParams_returnsEnrichedGroups() throws Exception {
        UsagerSummaryDTO summary = new UsagerSummaryDTO(
                USAGER_ID,
                "GNB-2026-00001",
                "Camara",
                "Mamadou",
                "GNB",
                TypeUsager.DIASPORA,
                null,
                null,
                true
        );
        when(usagerDoublonAvanceService.detecter(
                eq("Camara"),
                eq("Mamadou"),
                eq(LocalDate.of(1990, 1, 1)),
                eq("GNB"),
                eq("AB-1234"),
                any(UUID.class),
                isNull()
        )).thenReturn(List.of(
                new DoublonGroupDTO(List.of(summary), "EXACT_NOM_DATE_NATIONALITE", 1.0),
                new DoublonGroupDTO(List.of(summary), "NUMERO_DOCUMENT", 1.0)
        ));

        mockMvc.perform(get("/usagers/doublons")
                        .param("nom", "Camara")
                        .param("prenom", "Mamadou")
                        .param("dateNaissance", "1990-01-01")
                        .param("nationalite", "GNB")
                        .param("numeroDocument", "AB-1234"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].motif").value("EXACT_NOM_DATE_NATIONALITE"))
                .andExpect(jsonPath("$.data[0].score").value(1.0))
                .andExpect(jsonPath("$.data[0].similaires[0].id").value(USAGER_ID.toString()))
                .andExpect(jsonPath("$.data[1].motif").value("NUMERO_DOCUMENT"));

        verify(usagerDoublonAvanceService).detecter(
                eq("Camara"),
                eq("Mamadou"),
                eq(LocalDate.of(1990, 1, 1)),
                eq("GNB"),
                eq("AB-1234"),
                any(UUID.class),
                isNull()
        );
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void doublons_incompleteCriteria_returnsEmptyArray() throws Exception {
        when(usagerDoublonAvanceService.detecter(
                isNull(), isNull(), isNull(), isNull(), isNull(), any(UUID.class), isNull()
        )).thenReturn(List.of());

        mockMvc.perform(get("/usagers/doublons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void doublons_asCaissier_forbidden() throws Exception {
        mockMvc.perform(get("/usagers/doublons")
                        .param("nom", "Camara")
                        .param("dateNaissance", "1990-01-01")
                        .param("nationalite", "GNB"))
                .andExpect(status().isForbidden());
    }
}

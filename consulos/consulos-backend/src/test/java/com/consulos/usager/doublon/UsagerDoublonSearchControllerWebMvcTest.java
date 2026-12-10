package com.consulos.usager.doublon;

import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import com.consulos.usager.TypeUsager;
import com.consulos.usager.dto.DoublonGroupDTO;
import com.consulos.usager.dto.UsagerSummaryDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = UsagerDoublonSearchController.class)
class UsagerDoublonSearchControllerWebMvcTest {

    private static final UUID USAGER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsagerDoublonAvanceService usagerDoublonAvanceService;

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void search_withBody_returnsGroups() throws Exception {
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
                new DoublonGroupDTO(List.of(summary), "NUMERO_DOCUMENT", 1.0)
        ));

        mockMvc.perform(post("/usagers/doublons/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"Camara",
                                  "prenom":"Mamadou",
                                  "dateNaissance":"1990-01-01",
                                  "nationalite":"GNB",
                                  "numeroDocument":"AB-1234"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].motif").value("NUMERO_DOCUMENT"));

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
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void search_asCaissier_forbidden() throws Exception {
        mockMvc.perform(post("/usagers/doublons/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Camara\"}"))
                .andExpect(status().isForbidden());
    }
}

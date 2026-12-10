package com.consulos.organisation.conservation;

import com.consulos.common.PageResponse;
import com.consulos.organisation.conservation.dto.ConservationPolitiqueDTO;
import com.consulos.organisation.conservation.dto.DocumentEcheanceDTO;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = OrganisationConservationController.class)
class OrganisationConservationControllerWebMvcTest {

    private static final UUID POLITIQUE_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID DOCUMENT_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrganisationConservationService conservationService;

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void list_asSuperviseur_returns200() throws Exception {
        when(conservationService.list(any(UUID.class))).thenReturn(List.of(
                new ConservationPolitiqueDTO(
                        POLITIQUE_ID,
                        TypeDocumentConservation.PASSEPORT,
                        84,
                        true,
                        LocalDateTime.of(2026, 1, 1, 0, 0)
                )
        ));

        mockMvc.perform(get("/organisations/me/conservation-documentaire"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].typeDocument").value("PASSEPORT"))
                .andExpect(jsonPath("$.data[0].dureeMois").value(84));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void put_asAdmin_returns200() throws Exception {
        when(conservationService.upsert(eq(TypeDocumentConservation.CNI), any(), any(UUID.class)))
                .thenReturn(new ConservationPolitiqueDTO(
                        POLITIQUE_ID,
                        TypeDocumentConservation.CNI,
                        36,
                        true,
                        LocalDateTime.of(2026, 3, 10, 12, 0)
                ));

        mockMvc.perform(put("/organisations/me/conservation-documentaire/{type}", "CNI")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dureeMois":36,"actif":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.typeDocument").value("CNI"))
                .andExpect(jsonPath("$.data.dureeMois").value(36));
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void put_asSuperviseur_returns403() throws Exception {
        mockMvc.perform(put("/organisations/me/conservation-documentaire/{type}", "CNI")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dureeMois":36,"actif":true}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void put_invalidDuree_returns400() throws Exception {
        mockMvc.perform(put("/organisations/me/conservation-documentaire/{type}", "PASSEPORT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dureeMois":0,"actif":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void echeances_asAdmin_returnsPageWithoutDelete() throws Exception {
        when(conservationService.echeances(any(UUID.class), any(Pageable.class)))
                .thenReturn(new PageResponse<>(
                        List.of(new DocumentEcheanceDTO(
                                DOCUMENT_ID,
                                UUID.randomUUID(),
                                null,
                                "PASSEPORT",
                                "passeport.pdf",
                                OffsetDateTime.parse("2018-01-01T00:00:00Z"),
                                OffsetDateTime.parse("2025-01-01T00:00:00Z"),
                                84,
                                true
                        )),
                        1,
                        1,
                        0,
                        20,
                        true,
                        true
                ));

        mockMvc.perform(get("/organisations/me/conservation-documentaire/echeances"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].documentId").value(DOCUMENT_ID.toString()))
                .andExpect(jsonPath("$.data.totalElements").value(1));

        verify(conservationService).echeances(any(UUID.class), any(Pageable.class));
        verify(conservationService, never()).upsert(any(), any(), any());
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void echeances_asAgent_returns403() throws Exception {
        mockMvc.perform(get("/organisations/me/conservation-documentaire/echeances"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }
}

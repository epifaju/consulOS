package com.consulos.fileattente;

import com.consulos.common.BusinessException;
import com.consulos.fileattente.dto.FileTicketDTO;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = FileAttenteController.class)
class FileAttenteControllerWebMvcTest {

    private static final UUID TICKET_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID ACTOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileAttenteService fileAttenteService;

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void get_asAccueil_returns200() throws Exception {
        when(fileAttenteService.list(any(UUID.class), isNull(), isNull())).thenReturn(List.of(sampleDto()));

        mockMvc.perform(get("/file-attente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(TICKET_ID.toString()))
                .andExpect(jsonPath("$.data[0].statut").value("EN_ATTENTE"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void get_asCaissier_returns403() throws Exception {
        mockMvc.perform(get("/file-attente"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void postCreate_asAccueil_returns200() throws Exception {
        when(fileAttenteService.create(any(), any(UUID.class), eq(ACTOR_ID))).thenReturn(sampleDto());

        mockMvc.perform(post("/file-attente/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "typeService":"Passeport",
                                  "priorite":1,
                                  "guichetCible":"G2",
                                  "nomAffiche":"Martin"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.numeroJour").value(7))
                .andExpect(jsonPath("$.data.typeService").value("Passeport"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void postCreate_asAgent_returns403() throws Exception {
        mockMvc.perform(post("/file-attente/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"typeService":"Visa"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void postCreate_asCaissier_returns403() throws Exception {
        mockMvc.perform(post("/file-attente/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"typeService":"Visa"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void postAppeler_asAgent_returns200() throws Exception {
        FileTicketDTO appele = new FileTicketDTO(
                TICKET_ID, 7, LocalDate.of(2026, 3, 10), FileTicketStatut.APPELE,
                null, null, "Passeport", 1, "G2", ACTOR_ID,
                LocalDateTime.of(2026, 3, 10, 9, 5), null, "Martin",
                LocalDateTime.of(2026, 3, 10, 9, 0)
        );
        when(fileAttenteService.appeler(eq(TICKET_ID), any(UUID.class), eq(ACTOR_ID))).thenReturn(appele);

        mockMvc.perform(post("/file-attente/tickets/{id}/appeler", TICKET_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("APPELE"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void postAppeler_asAccueil_returns403() throws Exception {
        mockMvc.perform(post("/file-attente/tickets/{id}/appeler", TICKET_ID))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void postPrendreTerminerNoShow_asAgent_returns200() throws Exception {
        when(fileAttenteService.prendre(eq(TICKET_ID), any(UUID.class), eq(ACTOR_ID))).thenReturn(sampleDto(FileTicketStatut.EN_SERVICE));
        when(fileAttenteService.terminer(eq(TICKET_ID), any(UUID.class), eq(ACTOR_ID))).thenReturn(sampleDto(FileTicketStatut.TERMINE));
        when(fileAttenteService.noShow(eq(TICKET_ID), any(UUID.class), eq(ACTOR_ID))).thenReturn(sampleDto(FileTicketStatut.NO_SHOW));

        mockMvc.perform(post("/file-attente/tickets/{id}/prendre", TICKET_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("EN_SERVICE"));
        mockMvc.perform(post("/file-attente/tickets/{id}/terminer", TICKET_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("TERMINE"));
        mockMvc.perform(post("/file-attente/tickets/{id}/no-show", TICKET_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("NO_SHOW"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void postAnnuler_asAccueil_returns200() throws Exception {
        when(fileAttenteService.annuler(eq(TICKET_ID), any(UUID.class), eq(ACTOR_ID)))
                .thenReturn(sampleDto(FileTicketStatut.ANNULE));

        mockMvc.perform(post("/file-attente/tickets/{id}/annuler", TICKET_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("ANNULE"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void patchPriorite_asSuperviseur_returns200() throws Exception {
        when(fileAttenteService.updatePriorite(eq(TICKET_ID), any(), any(UUID.class), eq(ACTOR_ID)))
                .thenReturn(sampleDto());

        mockMvc.perform(patch("/file-attente/tickets/{id}/priorite", TICKET_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priorite":9}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void patchPriorite_asAgent_returns403() throws Exception {
        mockMvc.perform(patch("/file-attente/tickets/{id}/priorite", TICKET_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priorite":9}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void postAppeler_notFound_returns404() throws Exception {
        when(fileAttenteService.appeler(any(UUID.class), any(UUID.class), any(UUID.class)))
                .thenThrow(new BusinessException("FILE_TICKET_NOT_FOUND", "Ticket introuvable", HttpStatus.NOT_FOUND));

        mockMvc.perform(post("/file-attente/tickets/{id}/appeler", TICKET_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("FILE_TICKET_NOT_FOUND"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void postAppeler_invalidTransition_returns409() throws Exception {
        when(fileAttenteService.appeler(any(UUID.class), any(UUID.class), any(UUID.class)))
                .thenThrow(new BusinessException(
                        "FILE_INVALID_TRANSITION",
                        "Transition EN_SERVICE → APPELE non autorisée",
                        HttpStatus.CONFLICT));

        mockMvc.perform(post("/file-attente/tickets/{id}/appeler", TICKET_ID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("FILE_INVALID_TRANSITION"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void patchPriorite_missingBody_returns400() throws Exception {
        mockMvc.perform(patch("/file-attente/tickets/{id}/priorite", TICKET_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    private static FileTicketDTO sampleDto() {
        return sampleDto(FileTicketStatut.EN_ATTENTE);
    }

    private static FileTicketDTO sampleDto(FileTicketStatut statut) {
        return new FileTicketDTO(
                TICKET_ID,
                7,
                LocalDate.of(2026, 3, 10),
                statut,
                null,
                null,
                "Passeport",
                1,
                "G2",
                null,
                null,
                null,
                "Martin",
                LocalDateTime.of(2026, 3, 10, 9, 0)
        );
    }
}

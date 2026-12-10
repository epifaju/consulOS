package com.consulos.encaissement.export;

import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = EncaissementCsvExportController.class)
class EncaissementCsvExportControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EncaissementCsvExportService csvExportService;

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void exportCsv_asCaissier_returnsOkWithDispositionAndCsvType() throws Exception {
        LocalDate debut = LocalDate.of(2026, 9, 1);
        LocalDate fin = LocalDate.of(2026, 9, 30);
        byte[] csv = ("\uFEFFN° reçu;Date;Usager;Dossier;Service;Montant;Perçu;Devise;Mode;Statut\n")
                .getBytes(StandardCharsets.UTF_8);
        when(csvExportService.exportJournal(eq(debut), eq(fin), any(UUID.class))).thenReturn(csv);

        mockMvc.perform(get("/encaissements/export/csv")
                        .param("dateDebut", "2026-09-01")
                        .param("dateFin", "2026-09-30"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"journal-caisse-2026-09-01_2026-09-30.csv\""))
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andExpect(content().bytes(csv));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void exportCsv_withoutDateFin_defaultsFilenameToSameDay() throws Exception {
        LocalDate debut = LocalDate.of(2026, 9, 1);
        byte[] csv = "N° reçu;Date\n".getBytes(StandardCharsets.UTF_8);
        when(csvExportService.exportJournal(eq(debut), eq(debut), any(UUID.class))).thenReturn(csv);

        mockMvc.perform(get("/encaissements/export/csv").param("dateDebut", "2026-09-01"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"journal-caisse-2026-09-01_2026-09-01.csv\""));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void exportCsv_asAgent_returnsForbidden() throws Exception {
        mockMvc.perform(get("/encaissements/export/csv").param("dateDebut", "2026-09-01"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
        verifyNoInteractions(csvExportService);
    }
}

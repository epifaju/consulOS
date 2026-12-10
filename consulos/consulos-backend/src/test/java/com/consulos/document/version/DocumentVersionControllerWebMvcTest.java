package com.consulos.document.version;

import com.consulos.common.NotFoundResourceExceptionHandler;
import com.consulos.document.dto.DocumentDTO;
import com.consulos.document.dto.DownloadUrlDTO;
import com.consulos.document.version.dto.DocumentVersionDTO;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = DocumentVersionController.class)
@Import(NotFoundResourceExceptionHandler.class)
class DocumentVersionControllerWebMvcTest {

    private static final UUID DOC_ID = UUID.fromString("2b436033-f2ab-4fe2-82ff-be48c5e40b8d");
    private static final UUID ORG_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DocumentVersionService documentVersionService;

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void list_asAgent_returnsOk() throws Exception {
        when(documentVersionService.listVersions(eq(DOC_ID), eq(ORG_ID)))
                .thenReturn(List.of(new DocumentVersionDTO(
                        DOC_ID, 2, "scan.pdf", "application/pdf", 4L,
                        OffsetDateTime.parse("2026-01-01T12:00:00Z"), null, true)));

        mockMvc.perform(get("/documents/{id}/versions", DOC_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].versionNumber").value(2))
                .andExpect(jsonPath("$.data[0].isCurrent").value(true));

        verify(documentVersionService).listVersions(DOC_ID, ORG_ID);
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void list_asAccueil_returns403() throws Exception {
        mockMvc.perform(get("/documents/{id}/versions", DOC_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

        verifyNoInteractions(documentVersionService);
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void downloadUrl_asCaissier_returnsOk() throws Exception {
        when(documentVersionService.getVersionDownloadUrl(eq(DOC_ID), eq(1), eq(ORG_ID)))
                .thenReturn(new DownloadUrlDTO(
                        "https://minio/v1", OffsetDateTime.parse("2026-01-01T12:15:00Z")));

        mockMvc.perform(get("/documents/{id}/versions/{n}/download-url", DOC_ID, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").value("https://minio/v1"));

        verify(documentVersionService).getVersionDownloadUrl(DOC_ID, 1, ORG_ID);
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void restore_asAgent_returnsOk() throws Exception {
        DocumentDTO dto = new DocumentDTO(
                DOC_ID, null, null, "old.pdf", "old.pdf", "PASSEPORT",
                "application/pdf", 10L, null, 4, null, null
        );
        when(documentVersionService.restoreVersion(eq(DOC_ID), eq(1), eq(ORG_ID))).thenReturn(dto);

        mockMvc.perform(post("/documents/{id}/versions/{n}/restore", DOC_ID, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(4))
                .andExpect(jsonPath("$.data.nomOriginal").value("old.pdf"));

        verify(documentVersionService).restoreVersion(DOC_ID, 1, ORG_ID);
    }

    @Test
    @WithConsulosUser(role = "ROLE_ACCUEIL")
    void restore_asAccueil_returns403() throws Exception {
        mockMvc.perform(post("/documents/{id}/versions/{n}/restore", DOC_ID, 1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

        verifyNoInteractions(documentVersionService);
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void restore_asCaissier_returns403() throws Exception {
        mockMvc.perform(post("/documents/{id}/versions/{n}/restore", DOC_ID, 1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

        verifyNoInteractions(documentVersionService);
    }
}

package com.consulos.ai;

import com.consulos.ai.dto.AiAssistDTO;
import com.consulos.ai.dto.AiStatusDTO;
import com.consulos.common.BusinessException;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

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

@ConsulosWebMvcTest(controllers = AiAssistController.class)
@TestPropertySource(properties = "consulos.ai.enabled=true")
class AiAssistControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AiAssistService aiAssistService;

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void status_asSuperviseur_ok() throws Exception {
        when(aiAssistService.status()).thenReturn(new AiStatusDTO(
                true, "mock", false, List.of("SUMMARY", "COMMENT_SUGGESTION", "DRAFT_HELP")
        ));

        mockMvc.perform(get("/ai/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.provider").value("mock"))
                .andExpect(jsonPath("$.data.allowExternal").value(false));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void status_asAgent_forbidden() throws Exception {
        mockMvc.perform(get("/ai/status"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void summary_asAgent_ok() throws Exception {
        UUID dossierId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID requestId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        when(aiAssistService.summarize(eq(dossierId), any(), any(UUID.class), any(UUID.class)))
                .thenReturn(new AiAssistDTO(
                        requestId,
                        dossierId,
                        AiAssistKind.SUMMARY,
                        "Résumé mock",
                        "mock",
                        "mock",
                        OffsetDateTime.parse("2026-03-10T10:00:00Z"),
                        AiAssistService.DISCLAIMER
                ));

        mockMvc.perform(post("/ai/dossiers/{id}/summary", dossierId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locale\":\"fr\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kind").value("SUMMARY"))
                .andExpect(jsonPath("$.data.text").value("Résumé mock"))
                .andExpect(jsonPath("$.data.disclaimer").value(AiAssistService.DISCLAIMER));
    }

    @Test
    @WithConsulosUser(role = "ROLE_CAISSIER")
    void summary_asCaissier_forbidden() throws Exception {
        UUID dossierId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

        mockMvc.perform(post("/ai/dossiers/{id}/summary", dossierId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void commentSuggestion_decisionForbidden() throws Exception {
        UUID dossierId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        when(aiAssistService.suggestComment(eq(dossierId), any(), any(UUID.class), any(UUID.class)))
                .thenThrow(new BusinessException(
                        "AI_DECISION_FORBIDDEN",
                        "interdit",
                        HttpStatus.BAD_REQUEST
                ));

        mockMvc.perform(post("/ai/dossiers/{id}/comment-suggestion", dossierId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"intent\":\"accorder le visa\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("AI_DECISION_FORBIDDEN"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void draftHelp_externalBlocked() throws Exception {
        UUID dossierId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        when(aiAssistService.draftHelp(eq(dossierId), any(), any(UUID.class), any(UUID.class)))
                .thenThrow(new BusinessException(
                        "AI_EXTERNAL_BLOCKED",
                        "bloqué",
                        HttpStatus.SERVICE_UNAVAILABLE
                ));

        mockMvc.perform(post("/ai/dossiers/{id}/draft-help", dossierId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"draft\":\"Texte neutre\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("AI_EXTERNAL_BLOCKED"));
    }
}

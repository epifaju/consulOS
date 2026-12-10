package com.consulos.audit.retention;

import com.consulos.audit.retention.dto.AuditRetentionPurgeResultDTO;
import com.consulos.audit.retention.dto.AuditRetentionRunDTO;
import com.consulos.audit.retention.dto.AuditRetentionSettingsDTO;
import com.consulos.common.PageResponse;
import com.consulos.testsupport.ConsulosWebMvcTest;
import com.consulos.testsupport.WithConsulosUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ConsulosWebMvcTest(controllers = AuditRetentionController.class)
class AuditRetentionControllerWebMvcTest {

    private static final UUID ORG_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID RUN_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuditRetentionService auditRetentionService;

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void getSettings_asAdmin_returns200() throws Exception {
        when(auditRetentionService.getSettings(ORG_ID)).thenReturn(
                new AuditRetentionSettingsDTO(ORG_ID, 5, OffsetDateTime.parse("2026-01-01T00:00:00Z"), null));

        mockMvc.perform(get("/organisations/me/audit-retention"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.retentionYears").value(5));
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void getSettings_asSuperviseur_returns200() throws Exception {
        when(auditRetentionService.getSettings(ORG_ID)).thenReturn(
                new AuditRetentionSettingsDTO(ORG_ID, 5, OffsetDateTime.parse("2026-01-01T00:00:00Z"), null));

        mockMvc.perform(get("/organisations/me/audit-retention"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.retentionYears").value(5));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void getSettings_asAgent_returns403() throws Exception {
        mockMvc.perform(get("/organisations/me/audit-retention"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

        verifyNoInteractions(auditRetentionService);
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void putSettings_asAdmin_returns200() throws Exception {
        when(auditRetentionService.updateSettings(ORG_ID, 7, USER_ID)).thenReturn(
                new AuditRetentionSettingsDTO(ORG_ID, 7, OffsetDateTime.parse("2026-01-01T00:00:00Z"), USER_ID));

        mockMvc.perform(put("/organisations/me/audit-retention")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"retentionYears\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.retentionYears").value(7));

        verify(auditRetentionService).updateSettings(ORG_ID, 7, USER_ID);
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void putSettings_asAgent_returns403() throws Exception {
        mockMvc.perform(put("/organisations/me/audit-retention")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"retentionYears\":7}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

        verifyNoInteractions(auditRetentionService);
    }

    @Test
    @WithConsulosUser(role = "ROLE_SUPERVISEUR")
    void putSettings_asSuperviseur_returns403() throws Exception {
        mockMvc.perform(put("/organisations/me/audit-retention")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"retentionYears\":7}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(auditRetentionService);
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void putSettings_outOfBounds_returns400() throws Exception {
        mockMvc.perform(put("/organisations/me/audit-retention")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"retentionYears\":31}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        verifyNoInteractions(auditRetentionService);
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void purge_asAdmin_dryRun_returns200() throws Exception {
        when(auditRetentionService.purge(eq(ORG_ID), eq(true), eq(AuditRetentionTrigger.ADMIN), eq(USER_ID)))
                .thenReturn(new AuditRetentionPurgeResultDTO(12, 0, RUN_ID));

        mockMvc.perform(post("/organisations/me/audit-retention/purge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dryRun\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.candidatesCount").value(12))
                .andExpect(jsonPath("$.data.deletedCount").value(0))
                .andExpect(jsonPath("$.data.runId").value(RUN_ID.toString()));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void purge_asAgent_returns403() throws Exception {
        mockMvc.perform(post("/organisations/me/audit-retention/purge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dryRun\":false}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

        verifyNoInteractions(auditRetentionService);
    }

    @Test
    @WithConsulosUser(role = "ROLE_ADMIN")
    void listRuns_asAdmin_returnsPage() throws Exception {
        AuditRetentionRunDTO run = new AuditRetentionRunDTO(
                RUN_ID, ORG_ID,
                OffsetDateTime.parse("2026-01-01T02:30:00Z"),
                OffsetDateTime.parse("2026-01-01T02:30:01Z"),
                false, 5, 5, AuditRetentionTrigger.JOB, null
        );
        when(auditRetentionService.listRuns(eq(ORG_ID), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(run), 1, 1, 0, 20, true, true));

        mockMvc.perform(get("/organisations/me/audit-retention/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(RUN_ID.toString()))
                .andExpect(jsonPath("$.data.content[0].triggeredBy").value("JOB"));
    }

    @Test
    @WithConsulosUser(role = "ROLE_AGENT")
    void listRuns_asAgent_returns403() throws Exception {
        mockMvc.perform(get("/organisations/me/audit-retention/runs"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(auditRetentionService);
    }
}

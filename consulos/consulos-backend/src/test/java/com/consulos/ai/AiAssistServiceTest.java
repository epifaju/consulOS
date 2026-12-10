package com.consulos.ai;

import com.consulos.ai.dto.AiAssistDTO;
import com.consulos.ai.dto.AiCommentSuggestionRequestDTO;
import com.consulos.ai.dto.AiDraftHelpRequestDTO;
import com.consulos.ai.dto.AiSummaryRequestDTO;
import com.consulos.common.BusinessException;
import com.consulos.dossier.DossierCommentaireRepository;
import com.consulos.dossier.DossierEntity;
import com.consulos.dossier.DossierPriorite;
import com.consulos.dossier.DossierRepository;
import com.consulos.dossier.DossierStatut;
import com.consulos.dossier.TypeServiceEntity;
import com.consulos.dossier.TypeServiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiAssistServiceTest {

    @Mock
    private AiProperties properties;
    @Mock
    private AiAssistProvider aiAssistProvider;
    @Mock
    private AiDecisionGuard decisionGuard;
    @Mock
    private AiAssistRequestRepository requestRepository;
    @Mock
    private DossierRepository dossierRepository;
    @Mock
    private TypeServiceRepository typeServiceRepository;
    @Mock
    private DossierCommentaireRepository commentaireRepository;

    @InjectMocks
    private AiAssistService service;

    private UUID organisationId;
    private UUID actorUserId;
    private UUID dossierId;
    private DossierEntity dossier;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
        actorUserId = UUID.randomUUID();
        dossierId = UUID.randomUUID();
        dossier = new DossierEntity();
        dossier.setId(dossierId);
        dossier.setOrganisationId(organisationId);
        dossier.setReference("DOS-TEST-1");
        dossier.setStatut(DossierStatut.EN_REVUE);
        dossier.setPriorite(DossierPriorite.NORMALE);
        dossier.setTypeServiceId(UUID.randomUUID());
        dossier.setActif(true);
    }

    @Test
    void summarize_ok_persistsRequestWithoutCommentInsert() {
        when(properties.getProvider()).thenReturn("mock");
        when(dossierRepository.findByIdAndOrganisationIdAndActifTrue(dossierId, organisationId))
                .thenReturn(Optional.of(dossier));
        when(typeServiceRepository.findByIdAndOrganisationIdAndActifTrue(any(), any()))
                .thenReturn(Optional.of(typeService()));
        when(commentaireRepository.findByDossierIdOrderByCreatedAtDesc(dossierId)).thenReturn(List.of());
        when(aiAssistProvider.providerName()).thenReturn("mock");
        when(aiAssistProvider.assist(any(), any()))
                .thenReturn(new AiAssistProviderResult("Résumé mock", "mock"));
        when(requestRepository.save(any())).thenAnswer(inv -> {
            AiAssistRequestEntity e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            e.setCreatedAt(LocalDateTime.now());
            return e;
        });

        AiAssistDTO dto = service.summarize(
                dossierId, new AiSummaryRequestDTO("fr"), organisationId, actorUserId
        );

        assertThat(dto.kind()).isEqualTo(AiAssistKind.SUMMARY);
        assertThat(dto.text()).isEqualTo("Résumé mock");
        assertThat(dto.disclaimer()).isEqualTo(AiAssistService.DISCLAIMER);
        assertThat(dto.provider()).isEqualTo("mock");

        ArgumentCaptor<AiAssistRequestEntity> captor = ArgumentCaptor.forClass(AiAssistRequestEntity.class);
        verify(requestRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(AiAssistRequestStatus.SUCCESS);
        assertThat(captor.getValue().getCreatedBy()).isEqualTo(actorUserId);
        assertThat(captor.getValue().getUpdatedBy()).isEqualTo(actorUserId);
        verify(commentaireRepository, never()).save(any());
    }

    @Test
    void suggestComment_decisionForbidden_propagates() {
        when(properties.getProvider()).thenReturn("mock");
        when(dossierRepository.findByIdAndOrganisationIdAndActifTrue(dossierId, organisationId))
                .thenReturn(Optional.of(dossier));
        org.mockito.Mockito.doThrow(new BusinessException(
                "AI_DECISION_FORBIDDEN", "interdit", HttpStatus.BAD_REQUEST
        )).when(decisionGuard).assertNotDecisionRequest("accorder le visa");

        assertThatThrownBy(() -> service.suggestComment(
                dossierId,
                new AiCommentSuggestionRequestDTO("accorder le visa", "fr"),
                organisationId,
                actorUserId
        ))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("AI_DECISION_FORBIDDEN");

        verify(aiAssistProvider, never()).assist(any(), any());
        verify(requestRepository, never()).save(any());
    }

    @Test
    void draftHelp_httpProviderBlockedWhenExternalDisallowed() {
        when(properties.getProvider()).thenReturn("http");
        when(properties.isAllowExternal()).thenReturn(false);

        assertThatThrownBy(() -> service.draftHelp(
                dossierId,
                new AiDraftHelpRequestDTO("Brouillon neutre", null, "fr"),
                organisationId,
                actorUserId
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("AI_EXTERNAL_BLOCKED");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });

        verify(dossierRepository, never()).findByIdAndOrganisationIdAndActifTrue(any(), any());
    }

    @Test
    void draftHelp_localNonLoopbackBlockedWhenExternalDisallowed() {
        when(properties.getProvider()).thenReturn("local");
        when(properties.isAllowExternal()).thenReturn(false);
        AiProperties.Local local = new AiProperties.Local();
        local.setBaseUrl("http://ollama.internal:11434");
        when(properties.getLocal()).thenReturn(local);

        assertThatThrownBy(() -> service.draftHelp(
                dossierId,
                new AiDraftHelpRequestDTO("Brouillon neutre", null, "fr"),
                organisationId,
                actorUserId
        ))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("AI_EXTERNAL_BLOCKED");

        verify(dossierRepository, never()).findByIdAndOrganisationIdAndActifTrue(any(), any());
    }

    @Test
    void draftHelp_localLoopbackAllowedWithoutExternal() {
        when(properties.getProvider()).thenReturn("local");
        when(properties.isAllowExternal()).thenReturn(false);
        AiProperties.Local local = new AiProperties.Local();
        local.setBaseUrl("http://127.0.0.1:11434");
        when(properties.getLocal()).thenReturn(local);
        when(dossierRepository.findByIdAndOrganisationIdAndActifTrue(dossierId, organisationId))
                .thenReturn(Optional.of(dossier));
        when(typeServiceRepository.findByIdAndOrganisationIdAndActifTrue(any(), any()))
                .thenReturn(Optional.of(typeService()));
        when(commentaireRepository.findByDossierIdOrderByCreatedAtDesc(dossierId)).thenReturn(List.of());
        when(aiAssistProvider.providerName()).thenReturn("local");
        when(aiAssistProvider.assist(any(), any()))
                .thenReturn(new AiAssistProviderResult("Aide locale", "local"));
        when(requestRepository.save(any())).thenAnswer(inv -> {
            AiAssistRequestEntity e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            e.setCreatedAt(LocalDateTime.now());
            return e;
        });

        AiAssistDTO dto = service.draftHelp(
                dossierId,
                new AiDraftHelpRequestDTO("Brouillon neutre", null, "fr"),
                organisationId,
                actorUserId
        );

        assertThat(dto.provider()).isEqualTo("local");
        assertThat(dto.text()).isEqualTo("Aide locale");
    }

    @Test
    void summarize_otherOrg_returnsNotFound() {
        when(properties.getProvider()).thenReturn("mock");
        when(dossierRepository.findByIdAndOrganisationIdAndActifTrue(dossierId, organisationId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.summarize(dossierId, null, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("DOSSIER_NOT_FOUND");
    }

    private TypeServiceEntity typeService() {
        TypeServiceEntity ts = new TypeServiceEntity();
        ts.setId(dossier.getTypeServiceId());
        ts.setOrganisationId(organisationId);
        ts.setCode("PASSEPORT");
        ts.setLibelle("Passeport");
        ts.setActif(true);
        return ts;
    }
}

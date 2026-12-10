package com.consulos.ai;

import com.consulos.ai.dto.AiAssistDTO;
import com.consulos.ai.dto.AiCommentSuggestionRequestDTO;
import com.consulos.ai.dto.AiDraftHelpRequestDTO;
import com.consulos.ai.dto.AiStatusDTO;
import com.consulos.ai.dto.AiSummaryRequestDTO;
import com.consulos.common.ApiResponse;
import com.consulos.dossier.DossierSecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.ai", name = "enabled", havingValue = "true")
@Tag(name = "15 — IA assistive", description = "Aide à la rédaction (pas de décision automatisée)")
public class AiAssistController {

    private final AiAssistService aiAssistService;

    @GetMapping("/status")
    @PreAuthorize("hasAnyRole('SUPERVISEUR','ADMIN')")
    @Operation(summary = "Statut feature IA (flags + capacités)")
    public ApiResponse<AiStatusDTO> status() {
        return ApiResponse.ok(aiAssistService.status());
    }

    @PostMapping("/dossiers/{dossierId}/summary")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Résumé assistif d'un dossier")
    public ApiResponse<AiAssistDTO> summary(
            @PathVariable UUID dossierId,
            @RequestBody(required = false) @Valid AiSummaryRequestDTO body
    ) {
        UUID organisationId = DossierSecurityUtils.getOrganisationId();
        UUID actorUserId = DossierSecurityUtils.getUserId();
        return ApiResponse.ok(aiAssistService.summarize(dossierId, body, organisationId, actorUserId));
    }

    @PostMapping("/dossiers/{dossierId}/comment-suggestion")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Suggestion de commentaire (insertion manuelle uniquement)")
    public ApiResponse<AiAssistDTO> commentSuggestion(
            @PathVariable UUID dossierId,
            @RequestBody(required = false) @Valid AiCommentSuggestionRequestDTO body
    ) {
        UUID organisationId = DossierSecurityUtils.getOrganisationId();
        UUID actorUserId = DossierSecurityUtils.getUserId();
        return ApiResponse.ok(aiAssistService.suggestComment(dossierId, body, organisationId, actorUserId));
    }

    @PostMapping("/dossiers/{dossierId}/draft-help")
    @PreAuthorize("hasAnyRole('AGENT','SUPERVISEUR','ADMIN')")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Aide à la reformulation d'un brouillon")
    public ApiResponse<AiAssistDTO> draftHelp(
            @PathVariable UUID dossierId,
            @Valid @RequestBody AiDraftHelpRequestDTO body
    ) {
        UUID organisationId = DossierSecurityUtils.getOrganisationId();
        UUID actorUserId = DossierSecurityUtils.getUserId();
        return ApiResponse.ok(aiAssistService.draftHelp(dossierId, body, organisationId, actorUserId));
    }
}

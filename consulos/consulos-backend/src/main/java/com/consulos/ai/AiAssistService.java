package com.consulos.ai;

import com.consulos.ai.dto.AiAssistDTO;
import com.consulos.ai.dto.AiCommentSuggestionRequestDTO;
import com.consulos.ai.dto.AiDraftHelpRequestDTO;
import com.consulos.ai.dto.AiStatusDTO;
import com.consulos.ai.dto.AiSummaryRequestDTO;
import com.consulos.audit.Auditable;
import com.consulos.common.BusinessException;
import com.consulos.dossier.DossierCommentaireEntity;
import com.consulos.dossier.DossierCommentaireRepository;
import com.consulos.dossier.DossierEntity;
import com.consulos.dossier.DossierRepository;
import com.consulos.dossier.TypeServiceEntity;
import com.consulos.dossier.TypeServiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "consulos.ai", name = "enabled", havingValue = "true")
public class AiAssistService {

    public static final String DISCLAIMER =
            "Aide à la rédaction uniquement ; aucune décision automatique.";

    private static final List<String> CAPABILITIES = List.of(
            "SUMMARY", "COMMENT_SUGGESTION", "DRAFT_HELP"
    );

    private final AiProperties properties;
    private final AiAssistProvider aiAssistProvider;
    private final AiDecisionGuard decisionGuard;
    private final AiAssistRequestRepository requestRepository;
    private final DossierRepository dossierRepository;
    private final TypeServiceRepository typeServiceRepository;
    private final DossierCommentaireRepository commentaireRepository;

    public AiStatusDTO status() {
        return new AiStatusDTO(
                properties.isEnabled(),
                properties.getProvider(),
                properties.isAllowExternal(),
                CAPABILITIES
        );
    }

    @Transactional
    @Auditable(action = "AI_ASSIST_SUMMARY", entiteType = "DOSSIER")
    public AiAssistDTO summarize(
            UUID dossierId,
            AiSummaryRequestDTO request,
            UUID organisationId,
            UUID actorUserId
    ) {
        assertExternalAllowed();
        DossierEntity dossier = requireDossier(dossierId, organisationId);
        String locale = localeOf(request != null ? request.locale() : null);
        AiDossierContext context = buildContext(dossier, organisationId, locale, null, null, null);
        return execute(
                dossier,
                AiAssistKind.SUMMARY,
                context,
                fingerprint("SUMMARY", locale, "", "", ""),
                actorUserId
        );
    }

    @Transactional
    @Auditable(action = "AI_ASSIST_COMMENT_SUGGESTION", entiteType = "DOSSIER")
    public AiAssistDTO suggestComment(
            UUID dossierId,
            AiCommentSuggestionRequestDTO request,
            UUID organisationId,
            UUID actorUserId
    ) {
        assertExternalAllowed();
        DossierEntity dossier = requireDossier(dossierId, organisationId);
        String intent = request != null ? request.intent() : null;
        decisionGuard.assertNotDecisionRequest(intent);
        String locale = localeOf(request != null ? request.locale() : null);
        AiDossierContext context = buildContext(dossier, organisationId, locale, intent, null, null);
        return execute(
                dossier,
                AiAssistKind.COMMENT_SUGGESTION,
                context,
                fingerprint("COMMENT_SUGGESTION", locale, nullToEmpty(intent), "", ""),
                actorUserId
        );
    }

    @Transactional
    @Auditable(action = "AI_ASSIST_DRAFT_HELP", entiteType = "DOSSIER")
    public AiAssistDTO draftHelp(
            UUID dossierId,
            AiDraftHelpRequestDTO request,
            UUID organisationId,
            UUID actorUserId
    ) {
        assertExternalAllowed();
        if (request == null || request.draft() == null || request.draft().isBlank()) {
            throw new BusinessException("VALIDATION_ERROR", "draft est obligatoire", HttpStatus.BAD_REQUEST);
        }
        DossierEntity dossier = requireDossier(dossierId, organisationId);
        decisionGuard.assertNotDecisionRequest(request.draft(), request.instruction());
        String locale = localeOf(request.locale());
        AiDossierContext context = buildContext(
                dossier, organisationId, locale, null, request.draft(), request.instruction()
        );
        return execute(
                dossier,
                AiAssistKind.DRAFT_HELP,
                context,
                fingerprint(
                        "DRAFT_HELP",
                        locale,
                        "",
                        nullToEmpty(request.draft()),
                        nullToEmpty(request.instruction())
                ),
                actorUserId
        );
    }

    private AiAssistDTO execute(
            DossierEntity dossier,
            AiAssistKind kind,
            AiDossierContext context,
            String inputFingerprint,
            UUID actorUserId
    ) {
        AiAssistRequestEntity entity = new AiAssistRequestEntity();
        entity.setOrganisationId(dossier.getOrganisationId());
        entity.setDossierId(dossier.getId());
        entity.setKind(kind);
        entity.setProvider(aiAssistProvider.providerName());
        entity.setInputFingerprint(inputFingerprint);
        entity.setCreatedBy(actorUserId);
        entity.setUpdatedBy(actorUserId);

        try {
            AiAssistProviderResult result = aiAssistProvider.assist(kind, context);
            String text = result.text() != null ? result.text() : "";
            entity.setStatus(AiAssistRequestStatus.SUCCESS);
            entity.setOutputChars(text.length());
            entity.setErrorCode(null);
            AiAssistRequestEntity saved = requestRepository.save(entity);

            log.info(
                    "AI assist ok kind={} dossierId={} provider={} outputChars={}",
                    kind,
                    dossier.getId(),
                    aiAssistProvider.providerName(),
                    text.length()
            );

            return new AiAssistDTO(
                    saved.getId(),
                    dossier.getId(),
                    kind,
                    text,
                    aiAssistProvider.providerName(),
                    result.model(),
                    toOffset(saved.getCreatedAt()),
                    DISCLAIMER
            );
        } catch (BusinessException ex) {
            entity.setStatus(AiAssistRequestStatus.ERROR);
            entity.setOutputChars(0);
            entity.setErrorCode(ex.getErrorCode());
            requestRepository.save(entity);
            throw ex;
        } catch (RuntimeException ex) {
            entity.setStatus(AiAssistRequestStatus.ERROR);
            entity.setOutputChars(0);
            entity.setErrorCode("AI_PROVIDER_ERROR");
            requestRepository.save(entity);
            log.warn("AI provider failure kind={} dossierId={}: {}", kind, dossier.getId(), ex.getMessage());
            throw new BusinessException(
                    "AI_PROVIDER_ERROR",
                    "Échec du provider IA",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }
    }

    private void assertExternalAllowed() {
        String provider = properties.getProvider();
        if ("http".equalsIgnoreCase(provider) && !properties.isAllowExternal()) {
            throw new BusinessException(
                    "AI_EXTERNAL_BLOCKED",
                    "Appels IA externes bloqués (consulos.ai.allow-external=false)",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }
        if ("local".equalsIgnoreCase(provider) && !properties.isAllowExternal()) {
            AiProperties.Local local = properties.getLocal();
            String baseUrl = local != null ? local.getBaseUrl() : null;
            if (!AiLocalEndpointGuard.isLoopbackOrBlank(baseUrl)) {
                throw new BusinessException(
                        "AI_EXTERNAL_BLOCKED",
                        "Provider local IA hors loopback bloqué (consulos.ai.allow-external=false)",
                        HttpStatus.SERVICE_UNAVAILABLE
                );
            }
        }
    }

    private DossierEntity requireDossier(UUID dossierId, UUID organisationId) {
        return dossierRepository.findByIdAndOrganisationIdAndActifTrue(dossierId, organisationId)
                .orElseThrow(() -> new BusinessException(
                        "DOSSIER_NOT_FOUND",
                        "Dossier introuvable",
                        HttpStatus.NOT_FOUND
                ));
    }

    private AiDossierContext buildContext(
            DossierEntity dossier,
            UUID organisationId,
            String locale,
            String intent,
            String draft,
            String instruction
    ) {
        String typeCode = null;
        String typeLibelle = null;
        if (dossier.getTypeServiceId() != null) {
            TypeServiceEntity type = typeServiceRepository
                    .findByIdAndOrganisationIdAndActifTrue(dossier.getTypeServiceId(), organisationId)
                    .orElse(null);
            if (type != null) {
                typeCode = type.getCode();
                typeLibelle = type.getLibelle();
            }
        }

        List<String> excerpts = commentaireRepository
                .findByDossierIdOrderByCreatedAtDesc(dossier.getId())
                .stream()
                .limit(3)
                .map(DossierCommentaireEntity::getContenu)
                .map(AiAssistService::excerpt)
                .toList();

        return new AiDossierContext(
                dossier.getReference(),
                dossier.getStatut() != null ? dossier.getStatut().name() : null,
                typeCode,
                typeLibelle,
                dossier.getPriorite() != null ? dossier.getPriorite().name() : null,
                excerpts,
                locale,
                intent,
                draft != null ? truncate(draft, 2000) : null,
                instruction != null ? truncate(instruction, 500) : null
        );
    }

    private static String localeOf(String locale) {
        return MockAiAssistProvider.normalizeLocale(locale);
    }

    private static String excerpt(String content) {
        return truncate(content, 100);
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        if (trimmed.length() <= max) {
            return trimmed;
        }
        return trimmed.substring(0, max);
    }

    private static String fingerprint(String kind, String locale, String intent, String draft, String instruction) {
        String raw = kind + "|" + locale + "|" + intent + "|" + draft + "|" + instruction;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            return Integer.toHexString(raw.hashCode());
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static OffsetDateTime toOffset(java.time.LocalDateTime createdAt) {
        if (createdAt == null) {
            return OffsetDateTime.now(ZoneOffset.UTC);
        }
        return createdAt.atOffset(ZoneOffset.UTC);
    }
}

package com.consulos.usager.doublon;

import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerMapper;
import com.consulos.usager.dto.DoublonGroupDTO;
import com.consulos.usager.dto.UsagerSummaryDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UsagerDoublonAvanceService {

    private static final UUID NO_EXCLUDE_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final double EXACT_SCORE = 1.0;
    private static final double DOCUMENT_SCORE = 1.0;
    private static final double PHONETIC_SCORE = 0.92;

    private final UsagerDoublonCandidateRepository candidateRepository;
    private final UsagerMapper usagerMapper;
    private final UsagerDoublonsProperties properties;

    @Transactional(readOnly = true)
    public List<DoublonGroupDTO> detecter(
            String nom,
            String prenom,
            LocalDate dateNaissance,
            String nationalite,
            String numeroDocument,
            UUID organisationId,
            UUID excludeId
    ) {
        boolean hasNom = StringUtils.hasText(nom);
        boolean hasDate = dateNaissance != null;
        boolean hasNationalite = StringUtils.hasText(nationalite);
        boolean hasDocument = StringUtils.hasText(numeroDocument);

        boolean canExactOrPhonetic = hasNom && hasDate && hasNationalite;
        boolean canFuzzy = hasNom && (hasDate || hasNationalite);
        if (!hasDocument && !canExactOrPhonetic && !canFuzzy) {
            return List.of();
        }

        UUID effectiveExcludeId = excludeId != null ? excludeId : NO_EXCLUDE_ID;
        Set<UUID> claimed = new HashSet<>();
        List<DoublonGroupDTO> groups = new ArrayList<>();

        if (canExactOrPhonetic) {
            List<UsagerEntity> exact = candidateRepository.findExactNomDateNationalite(
                    organisationId, nom.trim(), dateNaissance, nationalite.trim(), effectiveExcludeId);
            addGroup(groups, claimed, exact, DoublonMotif.EXACT_NOM_DATE_NATIONALITE, EXACT_SCORE);
        }

        if (hasDocument) {
            String normalized = DocumentNumeroNormalizer.normalize(numeroDocument);
            if (StringUtils.hasText(normalized)) {
                List<UsagerEntity> byDoc = candidateRepository.findByNormalizedNumeroDocument(
                        organisationId, normalized, effectiveExcludeId);
                addGroup(groups, claimed, byDoc, DoublonMotif.NUMERO_DOCUMENT, DOCUMENT_SCORE);
            }
        }

        if (canExactOrPhonetic) {
            List<UsagerEntity> phoneticCandidates = candidateRepository.findByDateNaissanceAndNationalite(
                    organisationId, dateNaissance, nationalite.trim(), effectiveExcludeId);
            List<UsagerEntity> phoneticMatches = phoneticCandidates.stream()
                    .filter(u -> !claimed.contains(u.getId()))
                    .filter(u -> !exactNameMatch(nom, u.getNom()))
                    .filter(u -> phoneticMatch(nom, prenom, u))
                    .toList();
            addGroup(groups, claimed, phoneticMatches, DoublonMotif.PHONETIQUE, PHONETIC_SCORE);
        }

        if (canFuzzy) {
            double threshold = properties.getFuzzyThreshold();
            List<UsagerEntity> fuzzyCandidates = candidateRepository.findFuzzyGuardCandidates(
                    organisationId,
                    hasDate ? dateNaissance : null,
                    hasNationalite ? nationalite.trim() : null,
                    hasDate,
                    hasNationalite,
                    effectiveExcludeId
            );
            Map<UUID, ScoredUsager> fuzzyHits = new LinkedHashMap<>();
            for (UsagerEntity candidate : fuzzyCandidates) {
                if (claimed.contains(candidate.getId())) {
                    continue;
                }
                if (canExactOrPhonetic && exactNameMatch(nom, candidate.getNom())
                        && dateNaissance.equals(candidate.getDateNaissance())
                        && nationalite.trim().equals(candidate.getNationalite())) {
                    continue;
                }
                double score = NameSimilarity.combinedScore(
                        nom, prenom, candidate.getNom(), candidate.getPrenom());
                if (score >= threshold) {
                    fuzzyHits.putIfAbsent(candidate.getId(), new ScoredUsager(candidate, score));
                }
            }
            if (!fuzzyHits.isEmpty()) {
                double groupScore = fuzzyHits.values().stream()
                        .mapToDouble(ScoredUsager::score)
                        .max()
                        .orElse(threshold);
                List<UsagerEntity> entities = fuzzyHits.values().stream()
                        .map(ScoredUsager::entity)
                        .toList();
                addGroup(groups, claimed, entities, DoublonMotif.FUZZY, roundScore(groupScore));
            }
        }

        log.debug(
                "Doublons avancés org={} groupes={} claimed={}",
                organisationId,
                groups.size(),
                claimed.size()
        );
        return groups;
    }

    private void addGroup(
            List<DoublonGroupDTO> groups,
            Set<UUID> claimed,
            List<UsagerEntity> matches,
            DoublonMotif motif,
            double score
    ) {
        List<UsagerSummaryDTO> similaires = matches.stream()
                .filter(u -> claimed.add(u.getId()))
                .map(usagerMapper::toSummary)
                .toList();
        if (!similaires.isEmpty()) {
            groups.add(new DoublonGroupDTO(similaires, motif.name(), score));
        }
    }

    private static boolean phoneticMatch(String queryNom, String queryPrenom, UsagerEntity u) {
        if (!PhoneticEncoder.matches(queryNom, u.getNom())) {
            return false;
        }
        if (!StringUtils.hasText(queryPrenom)) {
            return true;
        }
        return PhoneticEncoder.matches(queryPrenom, u.getPrenom());
    }

    private static boolean exactNameMatch(String queryNom, String candidateNom) {
        return queryNom != null
                && candidateNom != null
                && queryNom.trim().equalsIgnoreCase(candidateNom.trim());
    }

    private static double roundScore(double score) {
        return Math.round(score * 1000.0) / 1000.0;
    }

    private record ScoredUsager(UsagerEntity entity, double score) {
    }
}

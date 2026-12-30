package com.consulos.usager.doublon;

import com.consulos.usager.UsagerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Requêtes candidats pour la détection avancée de doublons (sous-package usager.doublon).
 */
public interface UsagerDoublonCandidateRepository extends JpaRepository<UsagerEntity, UUID> {

    @Query("""
            SELECT u FROM UsagerEntity u
            WHERE u.organisationId = :orgId
              AND u.actif = true
              AND LOWER(u.nom) = LOWER(:nom)
              AND u.dateNaissance = :dateNaissance
              AND u.nationalite = :nationalite
              AND u.id <> :excludeId
            """)
    List<UsagerEntity> findExactNomDateNationalite(
            @Param("orgId") UUID orgId,
            @Param("nom") String nom,
            @Param("dateNaissance") LocalDate dateNaissance,
            @Param("nationalite") String nationalite,
            @Param("excludeId") UUID excludeId
    );

    @Query(value = """
            SELECT * FROM usagers u
            WHERE u.organisation_id = :orgId
              AND u.actif = true
              AND u.numero_document IS NOT NULL
              AND lower(replace(replace(u.numero_document, ' ', ''), '-', '')) = :normalized
              AND u.id <> :excludeId
            """, nativeQuery = true)
    List<UsagerEntity> findByNormalizedNumeroDocument(
            @Param("orgId") UUID orgId,
            @Param("normalized") String normalized,
            @Param("excludeId") UUID excludeId
    );

    @Query("""
            SELECT u FROM UsagerEntity u
            WHERE u.organisationId = :orgId
              AND u.actif = true
              AND u.dateNaissance = :dateNaissance
              AND u.nationalite = :nationalite
              AND u.id <> :excludeId
            """)
    List<UsagerEntity> findByDateNaissanceAndNationalite(
            @Param("orgId") UUID orgId,
            @Param("dateNaissance") LocalDate dateNaissance,
            @Param("nationalite") String nationalite,
            @Param("excludeId") UUID excludeId
    );

    @Query("""
            SELECT u FROM UsagerEntity u
            WHERE u.organisationId = :orgId
              AND u.actif = true
              AND u.id <> :excludeId
              AND (
                    (:hasDate = true AND u.dateNaissance = :dateNaissance)
                 OR (:hasNationalite = true AND u.nationalite = :nationalite)
              )
            """)
    List<UsagerEntity> findFuzzyGuardCandidates(
            @Param("orgId") UUID orgId,
            @Param("dateNaissance") LocalDate dateNaissance,
            @Param("nationalite") String nationalite,
            @Param("hasDate") boolean hasDate,
            @Param("hasNationalite") boolean hasNationalite,
            @Param("excludeId") UUID excludeId
    );
}

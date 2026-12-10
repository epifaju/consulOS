package com.consulos.fileattente;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FileTicketRepository extends JpaRepository<FileTicketEntity, UUID> {

    Optional<FileTicketEntity> findByIdAndOrganisationId(UUID id, UUID organisationId);

    @Query("""
            SELECT COALESCE(MAX(t.numeroJour), 0) FROM FileTicketEntity t
            WHERE t.organisationId = :organisationId AND t.dateFile = :dateFile
            """)
    int findMaxNumeroJour(@Param("organisationId") UUID organisationId, @Param("dateFile") LocalDate dateFile);

    @Query("""
            SELECT t FROM FileTicketEntity t
            WHERE t.organisationId = :organisationId
              AND t.dateFile = :dateFile
              AND (:statut IS NULL OR t.statut = :statut)
            ORDER BY t.priorite DESC, t.numeroJour ASC
            """)
    List<FileTicketEntity> findFileDuJour(
            @Param("organisationId") UUID organisationId,
            @Param("dateFile") LocalDate dateFile,
            @Param("statut") FileTicketStatut statut
    );
}

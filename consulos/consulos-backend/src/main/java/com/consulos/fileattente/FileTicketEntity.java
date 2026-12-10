package com.consulos.fileattente;

import com.consulos.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "file_tickets")
public class FileTicketEntity extends BaseEntity {

    @Column(name = "numero_jour", nullable = false)
    private Integer numeroJour;

    @Column(name = "date_file", nullable = false)
    private LocalDate dateFile;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FileTicketStatut statut;

    @Column(name = "usager_id")
    private UUID usagerId;

    @Column(name = "rdv_id")
    private UUID rdvId;

    @Column(name = "type_service", nullable = false, length = 200)
    private String typeService;

    @Column(nullable = false)
    private Integer priorite = 0;

    @Column(length = 100)
    private String guichet;

    @Column(name = "agent_id")
    private UUID agentId;

    @Column(name = "appele_at")
    private LocalDateTime appeleAt;

    @Column(name = "termine_at")
    private LocalDateTime termineAt;

    @Column(name = "nom_affiche", length = 200)
    private String nomAffiche;
}

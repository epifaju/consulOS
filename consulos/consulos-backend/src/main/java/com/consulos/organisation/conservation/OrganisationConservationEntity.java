package com.consulos.organisation.conservation;

import com.consulos.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "organisation_conservation_documentaire",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_org_conservation_type",
                columnNames = {"organisation_id", "type_document"}
        )
)
public class OrganisationConservationEntity extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "type_document", nullable = false, length = 60)
    private TypeDocumentConservation typeDocument;

    @Column(name = "duree_mois", nullable = false)
    private Integer dureeMois;

    @Column(nullable = false)
    private Boolean actif = true;
}

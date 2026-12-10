package com.consulos.usager.consentement;

import com.consulos.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "usager_consentements")
public class UsagerConsentementEntity extends BaseEntity {

    @Column(name = "usager_id", nullable = false)
    private UUID usagerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_consentement", nullable = false, length = 60)
    private TypeConsentement typeConsentement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConsentementDecision decision;

    @Column(name = "consentement_at", nullable = false)
    private OffsetDateTime consentementAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ConsentementCanal canal;

    @Column(columnDefinition = "TEXT")
    private String commentaire;
}

package com.consulos.partners.exchange;

import com.consulos.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "partner_exchanges")
public class PartnerExchangeEntity extends BaseEntity {

    @Column(name = "dossier_id", nullable = false)
    private UUID dossierId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Partner partner;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PartnerExchangeDirection direction = PartnerExchangeDirection.OUTBOUND;

    @Column(name = "request_fingerprint", nullable = false, length = 128)
    private String requestFingerprint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PartnerExchangeStatus status = PartnerExchangeStatus.PENDING;

    @Column(name = "result_code", length = 64)
    private String resultCode;

    @Column(name = "result_label", length = 255)
    private String resultLabel;
}

package com.consulos.ai;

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
@Table(name = "ai_assist_requests")
public class AiAssistRequestEntity extends BaseEntity {

    @Column(name = "dossier_id", nullable = false)
    private UUID dossierId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AiAssistKind kind;

    @Column(nullable = false, length = 20)
    private String provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AiAssistRequestStatus status;

    @Column(name = "input_fingerprint", length = 128)
    private String inputFingerprint;

    @Column(name = "output_chars")
    private Integer outputChars;

    @Column(name = "error_code", length = 50)
    private String errorCode;
}

package com.consulos.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AiAssistRequestRepository extends JpaRepository<AiAssistRequestEntity, UUID> {
}

package com.consulos.usager.consentement;

import com.consulos.usager.consentement.dto.ConsentementDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UsagerConsentementMapper {

    @Mapping(target = "enregistreParUserId", source = "createdBy")
    ConsentementDTO toDto(UsagerConsentementEntity entity);
}

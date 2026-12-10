package com.consulos.organisation.conservation;

import com.consulos.organisation.conservation.dto.ConservationPolitiqueDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OrganisationConservationMapper {

    ConservationPolitiqueDTO toDto(OrganisationConservationEntity entity);
}

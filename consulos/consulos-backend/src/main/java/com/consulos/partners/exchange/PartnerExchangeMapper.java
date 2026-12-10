package com.consulos.partners.exchange;

import com.consulos.partners.exchange.dto.PartnerExchangeDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PartnerExchangeMapper {

    PartnerExchangeDTO toDto(PartnerExchangeEntity entity);
}

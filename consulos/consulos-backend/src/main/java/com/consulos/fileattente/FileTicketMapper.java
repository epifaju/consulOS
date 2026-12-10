package com.consulos.fileattente;

import com.consulos.fileattente.dto.FileTicketDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FileTicketMapper {

    FileTicketDTO toDto(FileTicketEntity entity);
}

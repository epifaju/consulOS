package com.consulos.audit.retention;

import com.consulos.audit.retention.dto.AuditRetentionRunDTO;
import com.consulos.audit.retention.dto.AuditRetentionSettingsDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AuditRetentionMapper {

    AuditRetentionSettingsDTO toSettingsDto(OrganisationAuditSettingsEntity entity);

    AuditRetentionRunDTO toRunDto(AuditRetentionRunEntity entity);
}

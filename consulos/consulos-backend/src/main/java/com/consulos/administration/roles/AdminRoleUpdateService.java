package com.consulos.administration.roles;

import com.consulos.administration.RoleRepository;
import com.consulos.administration.dto.RoleDTO;
import com.consulos.administration.dto.RoleUpdateDTO;
import com.consulos.audit.Auditable;
import com.consulos.auth.entity.RoleEntity;
import com.consulos.common.BusinessException;
import com.consulos.security.MvpRoleAuthorizationReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminRoleUpdateService {

    private final RoleRepository roleRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    @Auditable(action = "ROLE_UPDATE", entiteType = "ROLE")
    public RoleDTO update(UUID id, RoleUpdateDTO dto) {
        RoleEntity role = roleRepository.findById(id)
                .orElseThrow(() -> new BusinessException("ROLE_NOT_FOUND", "Rôle introuvable", HttpStatus.NOT_FOUND));

        List<String> normalized = normalizeAndValidatePermissions(dto.permissions());

        if (dto.libelle() != null && !dto.libelle().isBlank()) {
            role.setLibelle(dto.libelle().trim());
        }
        role.setPermissions(writePermissionsJson(normalized));

        RoleEntity saved = roleRepository.save(role);
        log.info("Rôle mis à jour id={} code={}", saved.getId(), saved.getCode());
        return toDto(saved);
    }

    private List<String> normalizeAndValidatePermissions(List<String> permissions) {
        Set<String> known = MvpRoleAuthorizationReference.allKnownPermissions();
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String permission : permissions) {
            if (permission == null || permission.isBlank()) {
                continue;
            }
            String trimmed = permission.trim();
            if (!known.contains(trimmed)) {
                throw new BusinessException(
                        "ROLE_PERMISSION_INVALID",
                        "Permission inconnue du référentiel MVP: " + trimmed,
                        HttpStatus.BAD_REQUEST
                );
            }
            normalized.add(trimmed);
        }
        return new ArrayList<>(normalized);
    }

    private String writePermissionsJson(List<String> permissions) {
        try {
            return objectMapper.writeValueAsString(permissions);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(
                    "ROLE_PERMISSIONS_SERIALIZE",
                    "Impossible de sérialiser les permissions",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    private RoleDTO toDto(RoleEntity role) {
        return new RoleDTO(role.getId(), role.getCode(), role.getLibelle(), parseDbPermissions(role.getPermissions()));
    }

    private List<String> parseDbPermissions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }
}

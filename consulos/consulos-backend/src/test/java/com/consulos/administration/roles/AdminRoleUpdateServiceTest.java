package com.consulos.administration.roles;

import com.consulos.administration.RoleRepository;
import com.consulos.administration.dto.RoleDTO;
import com.consulos.administration.dto.RoleUpdateDTO;
import com.consulos.auth.entity.RoleEntity;
import com.consulos.common.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminRoleUpdateServiceTest {

    private static final UUID ROLE_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    @Mock
    private RoleRepository roleRepository;

    private AdminRoleUpdateService service;

    @BeforeEach
    void setUp() {
        service = new AdminRoleUpdateService(roleRepository, new ObjectMapper());
    }

    @Test
    void update_shouldPersistLibelleAndValidatedPermissions() {
        RoleEntity role = existingAgent();
        when(roleRepository.findById(ROLE_ID)).thenReturn(Optional.of(role));
        when(roleRepository.save(any(RoleEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        RoleDTO result = service.update(ROLE_ID, new RoleUpdateDTO(
                "Agent métier MAJ",
                List.of("usagers:read", "dossiers:write", "usagers:read")
        ));

        ArgumentCaptor<RoleEntity> captor = ArgumentCaptor.forClass(RoleEntity.class);
        verify(roleRepository).save(captor.capture());
        RoleEntity saved = captor.getValue();

        assertThat(saved.getCode()).isEqualTo("ROLE_AGENT");
        assertThat(saved.getLibelle()).isEqualTo("Agent métier MAJ");
        assertThat(saved.getPermissions()).isEqualTo("[\"usagers:read\",\"dossiers:write\"]");
        assertThat(result.libelle()).isEqualTo("Agent métier MAJ");
        assertThat(result.permissions()).containsExactly("usagers:read", "dossiers:write");
    }

    @Test
    void update_whenLibelleNull_shouldKeepExistingLibelle() {
        RoleEntity role = existingAgent();
        when(roleRepository.findById(ROLE_ID)).thenReturn(Optional.of(role));
        when(roleRepository.save(any(RoleEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        RoleDTO result = service.update(ROLE_ID, new RoleUpdateDTO(null, List.of("usagers:read")));

        assertThat(result.libelle()).isEqualTo("Agent métier");
        assertThat(result.permissions()).containsExactly("usagers:read");
    }

    @Test
    void update_whenUnknownId_shouldThrowNotFound() {
        when(roleRepository.findById(ROLE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(ROLE_ID, new RoleUpdateDTO("x", List.of("usagers:read"))))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("ROLE_NOT_FOUND");
                    assertThat(be.getStatus()).isEqualTo(org.springframework.http.HttpStatus.NOT_FOUND);
                });
    }

    @Test
    void update_whenPermissionOutsideReferential_shouldThrowBadRequest() {
        when(roleRepository.findById(ROLE_ID)).thenReturn(Optional.of(existingAgent()));

        assertThatThrownBy(() -> service.update(
                ROLE_ID,
                new RoleUpdateDTO("Agent", List.of("usagers:read", "reseau:write"))
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("ROLE_PERMISSION_INVALID");
                    assertThat(be.getStatus()).isEqualTo(org.springframework.http.HttpStatus.BAD_REQUEST);
                });
    }

    private static RoleEntity existingAgent() {
        RoleEntity role = new RoleEntity();
        role.setId(ROLE_ID);
        role.setCode("ROLE_AGENT");
        role.setLibelle("Agent métier");
        role.setPermissions("[\"dossiers:read\"]");
        return role;
    }
}

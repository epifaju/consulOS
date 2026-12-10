package com.consulos.administration.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Mise à jour d'un rôle système (hypothèse a — pas de rôles custom).
 * Le {@code code} n'est pas accepté : immuable.
 */
public record RoleUpdateDTO(
        @Size(max = 100) String libelle,
        @NotNull List<@Size(max = 100) String> permissions
) {
}

package com.electrofit.backend.dto.response;

import com.electrofit.backend.enums.Rol;

public record UsuarioResponse(
        Long id,
        String nombre,
        String apellido,
        String email,
        Rol rol,
        boolean activo) {
}

package com.electrofit.backend.dto.response;

import com.electrofit.backend.enums.Rol;

public record LoginResponse(
        String token,
        String nombre,
        String apellido,
        Rol rol) {
}

package com.asistencia.auth.dto;

import com.asistencia.auth.Usuario;
import com.asistencia.common.enums.RolUsuario;

import java.time.OffsetDateTime;

public record UsuarioMeResponse(
        Long id,
        String email,
        RolUsuario rol,
        boolean activo,
        OffsetDateTime ultimoAcceso
) {
    public static UsuarioMeResponse from(Usuario u) {
        return new UsuarioMeResponse(u.getId(), u.getEmail(), u.getRol(), u.isActivo(), u.getUltimoAcceso());
    }
}

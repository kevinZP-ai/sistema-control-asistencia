package com.asistencia.auth.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UsuarioMeResponse usuario
) {}

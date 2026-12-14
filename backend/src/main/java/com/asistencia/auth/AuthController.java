package com.asistencia.auth;

import com.asistencia.auth.dto.LoginRequest;
import com.asistencia.auth.dto.LoginResponse;
import com.asistencia.auth.dto.UsuarioMeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión corporativo con JWT y consulta del perfil autenticado (RF-01, RF-02)")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Autentica credenciales corporativas, registra último acceso y aplica bloqueo de 15 min tras 5 fallos.")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Consultar perfil autenticado", description = "Devuelve los datos y rol del usuario dueño del JWT.")
    public UsuarioMeResponse me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return authService.obtenerPerfilActual(currentUser.usuarioId());
    }
}

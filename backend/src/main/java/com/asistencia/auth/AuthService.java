package com.asistencia.auth;

import com.asistencia.auth.dto.LoginRequest;
import com.asistencia.auth.dto.LoginResponse;
import com.asistencia.auth.dto.UsuarioMeResponse;
import com.asistencia.common.exception.AccountLockedException;
import com.asistencia.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final int maxFailedAttempts;
    private final int lockDurationMinutes;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.security.max-failed-attempts:5}") int maxFailedAttempts,
            @Value("${app.security.lock-duration-minutes:15}") int lockDurationMinutes
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockDurationMinutes = lockDurationMinutes;
    }

    @Transactional(noRollbackFor = {BadCredentialsException.class, AccountLockedException.class})
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas."));

        if (!usuario.isActivo()) {
            throw new BadCredentialsException("La cuenta se encuentra inactiva.");
        }

        OffsetDateTime ahora = OffsetDateTime.now();
        if (usuario.estaBloqueado(ahora)) {
            throw new AccountLockedException(
                    "Cuenta bloqueada temporalmente por múltiples intentos fallidos. Intenta nuevamente más tarde."
            );
        }
        if (usuario.getBloqueadoHasta() != null) {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
        }

        if (!passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            int nuevosIntentos = usuario.getIntentosFallidos() + 1;
            usuario.setIntentosFallidos(nuevosIntentos);
            if (nuevosIntentos >= maxFailedAttempts) {
                usuario.setBloqueadoHasta(ahora.plusMinutes(lockDurationMinutes));
            }
            usuarioRepository.save(usuario);
            throw new BadCredentialsException("Credenciales inválidas.");
        }

        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuario.setUltimoAcceso(ahora);
        usuarioRepository.save(usuario);

        String token = jwtService.generarToken(usuario);
        return new LoginResponse(token, "Bearer", jwtService.getExpirationSeconds(), UsuarioMeResponse.from(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioMeResponse obtenerPerfilActual(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado."));
        return UsuarioMeResponse.from(usuario);
    }
}

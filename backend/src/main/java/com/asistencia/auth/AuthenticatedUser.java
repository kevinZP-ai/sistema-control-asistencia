package com.asistencia.auth;

import com.asistencia.common.enums.RolUsuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public record AuthenticatedUser(
        Long usuarioId,
        String email,
        RolUsuario rol,
        boolean activo
) implements UserDetails {

    public static AuthenticatedUser from(Usuario usuario) {
        return new AuthenticatedUser(usuario.getId(), usuario.getEmail(), usuario.getRol(), usuario.isActivo());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() { return ""; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isEnabled() { return activo; }
}

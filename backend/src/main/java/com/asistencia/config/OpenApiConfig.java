package com.asistencia.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API REST - Sistema de Control de Asistencia",
                version = "1.0.0",
                description = "Backend REST del Sistema de Control de Asistencia (Spring Boot 3.4 + Java 21 + PostgreSQL 18). "
                        + "Incluye autenticación JWT con bloqueo tras 5 intentos fallidos, control de acceso por roles (RBAC), "
                        + "CRUD de departamentos, empleados con borrado lógico, turnos sin tiempo de tolerancia, asignación "
                        + "histórica de turnos sin solapamientos (btree_gist), días festivos, tipos de novedad y bitácora de auditoría.",
                contact = @Contact(name = "Equipo Sistema de Control de Asistencia")
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Servidor local de desarrollo")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token JWT obtenido en POST /api/v1/auth/login. Ingresa únicamente el token (sin el prefijo 'Bearer ')."
)
public class OpenApiConfig {
}

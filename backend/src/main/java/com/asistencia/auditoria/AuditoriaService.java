package com.asistencia.auditoria;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditoriaService {

    private final AuditoriaEventoRepository repository;
    private final ObjectMapper objectMapper;

    public AuditoriaService(AuditoriaEventoRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AuditoriaEvento registrar(Long usuarioId, String entidad, Long entidadId, String accion,
                                     Object datosAnteriores, Object datosNuevos) {
        AuditoriaEvento evento = new AuditoriaEvento();
        evento.setUsuarioId(usuarioId);
        evento.setEntidad(entidad);
        evento.setEntidadId(entidadId);
        evento.setAccion(accion);
        evento.setDatosAnteriores(toJson(datosAnteriores));
        evento.setDatosNuevos(toJson(datosNuevos));
        evento.setIpOrigen(resolverIpActual());
        return repository.save(evento);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponse> listar(String entidad, Pageable pageable) {
        Page<AuditoriaEvento> page = (entidad != null && !entidad.isBlank())
                ? repository.findByEntidadIgnoreCase(entidad.trim(), pageable)
                : repository.findAll(pageable);
        return page.map(AuditoriaResponse::from);
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return str;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"No serializable\"}";
        }
    }

    private String resolverIpActual() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest req = servletAttrs.getRequest();
            String ip = req.getRemoteAddr();
            if (ip == null || ip.isBlank()) {
                return null;
            }
            String limpia = ip.trim();
            return limpia.length() > 64 ? limpia.substring(0, 64) : limpia;
        }
        return null;
    }
}

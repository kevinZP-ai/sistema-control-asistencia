package com.asistencia.asistencia;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AsistenciaScheduler {

    private static final Logger log = LoggerFactory.getLogger(AsistenciaScheduler.class);
    private final AsistenciaService asistenciaService;

    public AsistenciaScheduler(AsistenciaService asistenciaService) {
        this.asistenciaService = asistenciaService;
    }

    @Scheduled(cron = "0 59 23 * * *", zone = "${app.timezone:America/Bogota}")
    public void cierreDiarioAutomatico() {
        var resultado = asistenciaService.ejecutarCierreDiario(null, null);
        log.info("Cierre diario automático ejecutado para {}: festivo={}, evaluados={}, incompletos={}, justificados={}, ausentes={}",
                resultado.fecha(), resultado.esFestivo(), resultado.empleadosEvaluados(),
                resultado.incompletosMarcados(), resultado.justificadosGenerados(), resultado.ausentesGenerados());
    }
}

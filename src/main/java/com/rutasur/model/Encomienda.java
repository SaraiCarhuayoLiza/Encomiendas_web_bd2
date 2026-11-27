package com.rutasur.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Encomienda(
        Integer id,
        String codigoSeguimiento,
        Integer remitenteId,
        String remitenteNombre,
        String destinatarioNombre,
        String destinatarioDni,
        String descripcionPaquete,
        String ciudadDestino,
        BigDecimal costoEnvio,
        String estado,
        LocalDateTime fecha,
        String agenciaOrigen
) {
}

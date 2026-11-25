package com.rutasur.model;

import java.time.LocalDateTime;

public record EncomiendaRastreoResponse(
        Integer id,
        String estado,
        String agenciaOrigen,
        String ciudadDestino,
        String descripcionPaquete,
        LocalDateTime fecha
) {
}

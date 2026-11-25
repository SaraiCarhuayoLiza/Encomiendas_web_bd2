package com.rutasur.model;

import java.util.List;
import java.util.Map;

public record AuditoriaHorizontalResponse(
        String nodo,
        String tablaConsultada,
        int total,
        List<Encomienda> registros,
        Map<String, Integer> conteosPorNodo
) {
}

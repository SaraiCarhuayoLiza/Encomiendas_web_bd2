package com.rutasur.model;

import java.util.List;
import java.util.Map;

public record AuditoriaVerticalResponse(
        List<ClientePublico> publico,
        List<ClienteSensible> sensible,
        List<ClienteCompleto> completo,
        Map<String, Integer> conteos
) {
}
